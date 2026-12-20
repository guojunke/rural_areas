package com.ruralareas.adminnotice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.adminnotice.service.AdminNoticeService;
import com.ruralareas.adminnotice.vo.AdminNoticeVos.DetailVo;
import com.ruralareas.adminnotice.vo.AdminNoticeVos.EntryVo;
import com.ruralareas.adminnotice.vo.AdminNoticeVos.ListVo;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.support.FileStorage;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.supervisornotice.entity.SupervisorNotice;
import com.ruralareas.supervisornotice.entity.SupervisorNoticeEntry;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeEntryMapper;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 后台通知单管理只读查询实现。
 *
 * <p>这里只读取 app 端写入的 supervisor_notice 数据，不调用也不修改
 * supervisornotice 模块的任何权限/状态流转逻辑，确保 app 端行为完全不变。
 */
@Service
public class AdminNoticeServiceImpl implements AdminNoticeService {

  /** 与 app 端 NoticeAttachment.BIZ_TYPE 保持一致，仅用于读取附件字典。 */
  private static final String NOTICE_ATTACHMENT_BIZ = "supervisor_notice_entry";
  private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final SupervisorNoticeMapper noticeMapper;
  private final SupervisorNoticeEntryMapper entryMapper;
  private final FileStorage fileStorage;

  public AdminNoticeServiceImpl(SupervisorNoticeMapper noticeMapper,
                                SupervisorNoticeEntryMapper entryMapper,
                                FileStorage fileStorage) {
    this.noticeMapper = noticeMapper;
    this.entryMapper = entryMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public PageResult<ListVo> page(String status, Long projectId, Long tenderId, long pageNum, long pageSize) {
    // 后台同样执行标段隔离：超管/业主原样透传，施工/监理强制本人标段。
    ScopeFilter.Scope scope = ScopeFilter.resolve(projectId, tenderId);
    QueryWrapper<SupervisorNotice> wrapper = new QueryWrapper<>();
    if (status != null && !status.isBlank()) {
      wrapper.eq("status", status);
    }
    if (scope.hasTender()) {
      wrapper.eq("tender_id", scope.tenderId());
    }
    wrapper.orderByDesc("last_submit_at").orderByDesc("id");

    IPage<SupervisorNotice> page = noticeMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    List<SupervisorNotice> notices = page.getRecords();
    Map<Long, List<SupervisorNoticeEntry>> entryMap = entriesByNoticeIds(
        notices.stream().map(SupervisorNotice::getId).toList());
    Map<Long, List<String>> files = fileStorage.fileNamesByBusinessIds(
        NOTICE_ATTACHMENT_BIZ, firstEntryIds(entryMap));

    List<ListVo> rows = new ArrayList<>();
    for (SupervisorNotice notice : notices) {
      List<SupervisorNoticeEntry> entries = entryMap.getOrDefault(notice.getId(), List.of());
      SupervisorNoticeEntry first = entries.isEmpty() ? null : entries.get(0);
      String content = first == null ? "" : first.getContent();
      List<String> fileNameList = first == null ? List.of()
          : files.getOrDefault(first.getId(), List.of());
      rows.add(new ListVo(notice.getId(), notice.getSerialNo(), notice.getTitle(), notice.getStatus(),
          statusName(notice.getStatus()), content, notice.getIssuerName(), notice.getTenderId(),
          notice.getTenderName(), format(notice.getLastSubmitAt()), entries.size(), fileNameList));
    }
    return new PageResult<>(rows, page.getTotal());
  }

  @Override
  public DetailVo detail(Long id) {
    if (id == null) {
      throw new BizException("通知单不存在");
    }
    SupervisorNotice notice = noticeMapper.selectById(id);
    if (notice == null) {
      throw new BizException("通知单不存在");
    }
    // 详情同样按标段隔离，防止跨标段通过 id 读取。
    ScopeFilter.requireTenderAccess(notice.getTenderId());

    List<SupervisorNoticeEntry> entries = entryMapper.selectList(
        new QueryWrapper<SupervisorNoticeEntry>().eq("notice_id", id).orderByAsc("round"));
    Map<Long, List<String>> files = fileStorage.fileNamesByBusinessIds(
        NOTICE_ATTACHMENT_BIZ, entries.stream().map(SupervisorNoticeEntry::getId).toList());

    List<EntryVo> vos = new ArrayList<>();
    for (SupervisorNoticeEntry entry : entries) {
      vos.add(new EntryVo(entry.getRound(), entry.getPhase(), entry.getContent(), entry.getUserName(),
          format(entry.getGmtCreate()), entry.getReviewerName(), entry.getReviewComment(),
          format(entry.getReviewedAt()), files.getOrDefault(entry.getId(), List.of())));
    }
    return new DetailVo(notice.getId(), notice.getSerialNo(), notice.getTitle(), notice.getStatus(),
        statusName(notice.getStatus()), notice.getIssuerName(), notice.getTenderName(),
        format(notice.getLastSubmitAt()), vos);
  }

  @Override
  public void delete(Long id) {
    // 删除权限：仅超管(1)/业主(2)可写；施工/监理在第一道拦截器已被 403，这里再兜底一次。
    CurrentUser.Principal principal = CurrentUser.get();
    if (principal == null) {
      throw new BizException("登录状态已失效，请重新登录");
    }
    if (!principal.canWrite()) {
      throw new BizException("当前角色只有查看权限，无法删除通知单");
    }
    if (id == null) {
      throw new BizException("通知单不存在");
    }
    SupervisorNotice notice = noticeMapper.selectById(id);
    if (notice == null) {
      throw new BizException("通知单不存在");
    }
    // 超管/业主可跨标段；仍走统一标段校验，防止将来权限调整后越权。
    ScopeFilter.requireTenderAccess(notice.getTenderId());

    // 主表逻辑删除（is_deleted），轮次子表物理删除，避免残留孤儿记录。
    entryMapper.delete(new QueryWrapper<SupervisorNoticeEntry>().eq("notice_id", id));
    noticeMapper.deleteById(id);
  }

  private Map<Long, List<SupervisorNoticeEntry>> entriesByNoticeIds(List<Long> noticeIds) {
    Map<Long, List<SupervisorNoticeEntry>> result = new HashMap<>();
    if (noticeIds.isEmpty()) {
      return result;
    }
    List<SupervisorNoticeEntry> rows = entryMapper.selectList(
        new QueryWrapper<SupervisorNoticeEntry>().in("notice_id", noticeIds));
    for (SupervisorNoticeEntry row : rows) {
      result.computeIfAbsent(row.getNoticeId(), key -> new ArrayList<>()).add(row);
    }
    result.values().forEach(list -> list.sort(Comparator.comparingInt(SupervisorNoticeEntry::getRound)));
    return result;
  }

  private List<Long> firstEntryIds(Map<Long, List<SupervisorNoticeEntry>> entryMap) {
    List<Long> ids = new ArrayList<>();
    entryMap.values().forEach(list -> {
      if (!list.isEmpty()) {
        ids.add(list.get(0).getId());
      }
    });
    return ids;
  }

  private String statusName(String status) {
    if (status == null) {
      return "--";
    }
    return switch (status) {
      case "pending" -> "待回复";
      case "replied" -> "待审核";
      case "approved" -> "已通过";
      case "rejected" -> "已驳回";
      default -> status;
    };
  }

  private String format(LocalDateTime time) {
    return time == null ? "" : time.format(TIME_FORMAT);
  }
}

package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.Notice;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.NoticeMapper;
import com.ruralareas.mapper.NoticeTypeDictMapper;
import com.ruralareas.service.NoticeService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.vo.NoticeVo;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoticeServiceImpl implements NoticeService {

  private final NoticeMapper noticeMapper;
  private final NoticeTypeDictMapper noticeTypeMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public NoticeServiceImpl(NoticeMapper noticeMapper, NoticeTypeDictMapper noticeTypeMapper,
      FileAttachmentMapper attachmentMapper, FileStorage fileStorage) {
    this.noticeMapper = noticeMapper;
    this.noticeTypeMapper = noticeTypeMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public List<String> types() {
    return noticeTypeMapper.selectList(new QueryWrapper<com.ruralareas.entity.NoticeTypeDict>()
        .orderByAsc("id")).stream().map(com.ruralareas.entity.NoticeTypeDict::getName).toList();
  }

  @Override
  public PageResult<NoticeVo> page(Long projectId, Long tenderId, String type, String proType,
      long pageNum, long pageSize) {
    ScopeFilter.Scope scope = ScopeFilter.resolve(projectId, tenderId);
    IPage<NoticeVo> page = noticeMapper.selectNoticePage(
        new Page<>(pageNum, pageSize), scope.projectId(), scope.tenderId(), type, proType);
    Map<Long, List<String>> files = fileStorage.fileNamesByBusinessIds(
        FileAttachment.BIZ_NOTICE, page.getRecords().stream().map(NoticeVo::getId).toList());
    page.getRecords().forEach(row -> row.setFileNameList(files.getOrDefault(row.getId(), List.of())));
    return new PageResult<>(page.getRecords(), page.getTotal());
  }

  @Override
  @Transactional
  public void delete(Long id) {
    Notice notice = noticeMapper.selectById(id);
    if (notice == null) {
      throw new BizException("通知单不存在");
    }
    ScopeFilter.checkProjectId(notice.getProjectId());
    ScopeFilter.checkTenderId(notice.getTenderId());
    List<FileAttachment> attachments = attachmentMapper.selectList(new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_NOTICE).eq("business_id", id));
    noticeMapper.deleteById(id);
    attachmentMapper.delete(new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_NOTICE).eq("business_id", id));
    attachments.forEach(attachment -> fileStorage.deleteStored(attachment.getStoredPath()));
  }
}

package com.ruralareas.print.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.Tender;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.print.service.PrintService;
import com.ruralareas.print.support.WordDocWriter;
import com.ruralareas.print.vo.PrintVos.DocEntryVo;
import com.ruralareas.print.vo.PrintVos.DocRecordVo;
import com.ruralareas.print.vo.PrintVos.ImageVo;
import com.ruralareas.print.vo.PrintVos.PrintRecordVo;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.service.ProjectTypeService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.supervisornotice.entity.SupervisorNotice;
import com.ruralareas.supervisornotice.entity.SupervisorNoticeEntry;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeEntryMapper;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeMapper;
import com.ruralareas.supervisornotice.support.NoticeAttachment;
import com.ruralareas.supervisornotice.support.NoticeRoles;
import com.ruralareas.worklog.entity.WorkLog;
import com.ruralareas.worklog.entity.WorkLogEntry;
import com.ruralareas.worklog.mapper.WorkLogEntryMapper;
import com.ruralareas.worklog.mapper.WorkLogMapper;
import com.ruralareas.worklog.support.WorkLogAttachment;
import com.ruralareas.worklog.support.WorkLogRoles;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 打印资料业务实现。
 *
 * <p>三类数据分别来自通知单表与日志表，按筛选条件合并后统一排序；
 * 图片通过 {@link FileStorage} 按业务 id 批量读取，避免逐条查询。
 *
 * @author AI-Generated
 */
@Service
public class PrintServiceImpl implements PrintService {

    private static final String CATEGORY_NOTICE = "notice";
    private static final String CATEGORY_SUPERVISION = "supervision";
    private static final String CATEGORY_CONSTRUCTION = "construction";

    private final SupervisorNoticeMapper mNoticeMapper;
    private final SupervisorNoticeEntryMapper mNoticeEntryMapper;
    private final WorkLogMapper mWorkLogMapper;
    private final WorkLogEntryMapper mWorkLogEntryMapper;
    private final TenderMapper mTenderMapper;
    private final ProjectTypeMapper mProjectTypeMapper;
    private final ProjectTypeService mProjectTypeService;
    private final FileStorage mFileStorage;
    private final WordDocWriter mWordDocWriter;

    public PrintServiceImpl(SupervisorNoticeMapper noticeMapper,
                            SupervisorNoticeEntryMapper noticeEntryMapper,
                            WorkLogMapper workLogMapper,
                            WorkLogEntryMapper workLogEntryMapper,
                            TenderMapper tenderMapper,
                            ProjectTypeMapper projectTypeMapper,
                            ProjectTypeService projectTypeService,
                            FileStorage fileStorage,
                            WordDocWriter wordDocWriter) {
        mNoticeMapper = noticeMapper;
        mNoticeEntryMapper = noticeEntryMapper;
        mWorkLogMapper = workLogMapper;
        mWorkLogEntryMapper = workLogEntryMapper;
        mTenderMapper = tenderMapper;
        mProjectTypeMapper = projectTypeMapper;
        mProjectTypeService = projectTypeService;
        mFileStorage = fileStorage;
        mWordDocWriter = wordDocWriter;
    }

    @Override
    public PageResult<PrintRecordVo> list(String category, Long tenderId, String proType, Long proTypeId,
                                          long pageNum, long pageSize) {
        List<RawRecord> rows = collect(category, tenderId, proType, proTypeId, false);
        rows.sort(Comparator.comparing(RawRecord::time).reversed());
        int total = rows.size();
        int from = (int) Math.min(Integer.MAX_VALUE, Math.max(0, (pageNum - 1) * pageSize));
        int to = Math.min(total, from + (int) pageSize);
        List<PrintRecordVo> data = new ArrayList<>();
        if (from < to) {
            for (RawRecord row : rows.subList(from, to)) {
                data.add(row.record());
            }
        }
        return new PageResult<>(data, total);
    }

    @Override
    public List<DocRecordVo> documents(String category, Long tenderId, String proType, Long proTypeId) {
        List<RawRecord> rows = collect(category, tenderId, proType, proTypeId, true);
        List<DocRecordVo> result = new ArrayList<>();
        for (RawRecord row : rows) {
            result.add(row.document());
        }
        return result;
    }

    @Override
    public byte[] word(String category, Long tenderId, String proType, Long proTypeId) throws IOException {
        List<DocRecordVo> documents = documents(category, tenderId, proType, proTypeId);
        return mWordDocWriter.write("工程资料打印汇编", description(category, tenderId, proType, proTypeId), documents);
    }

    @Override
    public String description(String category, Long tenderId, String proType, Long proTypeId) {
        StringBuilder text = new StringBuilder("筛选条件：类别=").append(categoryName(category));
        if (tenderId != null) {
            Tender tender = mTenderMapper.selectById(tenderId);
            text.append("，标段=").append(tender == null ? tenderId : nullToEmpty(tender.getTenderName()));
        }
        if (proType != null && !proType.isBlank()) {
            String name = mProjectTypeService.typeNames().get(proType);
            text.append("，工程类型=").append(name == null ? proType : name);
        }
        if (proTypeId != null) {
            ProjectType item = mProjectTypeMapper.selectById(proTypeId);
            text.append("，工程量=").append(item == null ? proTypeId : nullToEmpty(item.getName()));
        }
        text.append("，生成时间=").append(NoticeRoles.format(LocalDateTime.now()));
        return text.toString();
    }

    /** 内部排序载体：time 用于时间正序，record 供列表，document 供 Word。 */
    private record RawRecord(LocalDateTime time, PrintRecordVo record, DocRecordVo document) {
    }

    private List<RawRecord> collect(String category, Long tenderId, String proType, Long proTypeId,
                                    boolean ascending) {
        CurrentUser.Principal user = requireUser();
        List<RawRecord> rows = new ArrayList<>();
        boolean includeNotice = category == null || category.isBlank() || CATEGORY_NOTICE.equals(category);
        boolean includeSupervision = category == null || category.isBlank() || CATEGORY_SUPERVISION.equals(category);
        boolean includeConstruction = category == null || category.isBlank() || CATEGORY_CONSTRUCTION.equals(category);
        if (includeNotice) {
            rows.addAll(collectNotices(user, tenderId, proType, proTypeId));
        }
        if (includeSupervision || includeConstruction) {
            rows.addAll(collectWorkLogs(user, category, tenderId, proType, proTypeId));
        }
        rows.sort(Comparator.comparing(RawRecord::time));
        if (!ascending) {
            java.util.Collections.reverse(rows);
        }
        return rows;
    }

    private List<RawRecord> collectNotices(CurrentUser.Principal user, Long tenderId, String proType,
                                           Long proTypeId) {
        List<String> statuses = NoticeRoles.visibleStatuses(user.roleId());
        if (statuses == null) {
            statuses = List.of(NoticeRoles.STATUS_PENDING, NoticeRoles.STATUS_REPLIED,
                NoticeRoles.STATUS_APPROVED, NoticeRoles.STATUS_REJECTED);
        }
        QueryWrapper<SupervisorNotice> wrapper = new QueryWrapper<>();
        wrapper.in("status", statuses);
        applyScope(wrapper, user, tenderId, proType, proTypeId);
        List<SupervisorNotice> notices = mNoticeMapper.selectList(wrapper);
        if (notices.isEmpty()) {
            return List.of();
        }
        List<Long> ids = notices.stream().map(SupervisorNotice::getId).toList();
        Map<Long, List<SupervisorNoticeEntry>> entryMap = new HashMap<>();
        for (SupervisorNoticeEntry entry : mNoticeEntryMapper.selectList(
            new QueryWrapper<SupervisorNoticeEntry>().in("notice_id", ids))) {
            entryMap.computeIfAbsent(entry.getNoticeId(), key -> new ArrayList<>()).add(entry);
        }
        entryMap.values().forEach(list -> list.sort(Comparator.comparingInt(SupervisorNoticeEntry::getRound)));

        List<Long> entryIds = new ArrayList<>();
        for (SupervisorNotice notice : notices) {
            List<SupervisorNoticeEntry> entries = entryMap.getOrDefault(notice.getId(), List.of());
            if (!entries.isEmpty()) {
                entryIds.add(entries.get(0).getId());
            }
        }
        Map<Long, List<ImageVo>> firstImages = images(NoticeAttachment.BIZ_TYPE, entryIds, true);

        List<RawRecord> rows = new ArrayList<>();
        for (SupervisorNotice notice : notices) {
            List<SupervisorNoticeEntry> entries = entryMap.getOrDefault(notice.getId(), List.of());
            SupervisorNoticeEntry first = entries.isEmpty() ? null : entries.get(0);
            String content = first == null ? "" : nullToEmpty(first.getContent());
            List<ImageVo> images = first == null ? List.of()
                : firstImages.getOrDefault(first.getId(), List.of());
            PrintRecordVo record = new PrintRecordVo(
                CATEGORY_NOTICE + ":" + notice.getId(), CATEGORY_NOTICE, "监理通知单", notice.getId(),
                nullToEmpty(notice.getTitle()), NoticeRoles.format(notice.getLastSubmitAt()), content,
                nullToEmpty(notice.getIssuerName()), nullToEmpty(notice.getStatus()),
                toInt(notice.getTenderId()), tenderName(notice.getTenderId()),
                nullToEmpty(notice.getProType()), proTypeName(notice.getProType()),
                notice.getProTypeId(), proQuantityName(notice.getProTypeId()),
                sumImages(entries, NoticeAttachment.BIZ_TYPE), images);
            DocRecordVo document = new DocRecordVo("监理通知单", nullToEmpty(notice.getTitle()),
                nullToEmpty(notice.getIssuerName()), NoticeRoles.format(notice.getLastSubmitAt()),
                tenderName(notice.getTenderId()), proTypeName(notice.getProType()),
                proQuantityName(notice.getProTypeId()), noticeEntries(entries, NoticeAttachment.BIZ_TYPE));
            rows.add(new RawRecord(notice.getLastSubmitAt() == null ? LocalDateTime.MIN
                : notice.getLastSubmitAt(), record, document));
        }
        return rows;
    }

    private List<RawRecord> collectWorkLogs(CurrentUser.Principal user, String category, Long tenderId,
                                            String proType, Long proTypeId) {
        List<String> statuses = List.of(WorkLogRoles.STATUS_APPROVED);
        long roleId = user.roleId() == null ? -1L : user.roleId();
        if (roleId == WorkLogRoles.ROLE_ADMIN || roleId == WorkLogRoles.ROLE_SUPERVISION) {
            statuses = List.of(WorkLogRoles.STATUS_PENDING, WorkLogRoles.STATUS_APPROVED,
                WorkLogRoles.STATUS_REJECTED);
        }
        QueryWrapper<WorkLog> wrapper = new QueryWrapper<>();
        wrapper.in("status", statuses);
        if (CATEGORY_SUPERVISION.equals(category)) {
            wrapper.eq("kind", WorkLogRoles.KIND_SUPERVISION);
        } else if (CATEGORY_CONSTRUCTION.equals(category)) {
            wrapper.eq("kind", WorkLogRoles.KIND_CONSTRUCTION);
        }
        applyScopeForLog(wrapper, user, tenderId, proType, proTypeId);
        List<WorkLog> logs = mWorkLogMapper.selectList(wrapper);
        if (logs.isEmpty()) {
            return List.of();
        }
        List<Long> ids = logs.stream().map(WorkLog::getId).toList();
        Map<Long, List<WorkLogEntry>> entryMap = new HashMap<>();
        for (WorkLogEntry entry : mWorkLogEntryMapper.selectList(
            new QueryWrapper<WorkLogEntry>().in("log_id", ids))) {
            entryMap.computeIfAbsent(entry.getLogId(), key -> new ArrayList<>()).add(entry);
        }
        entryMap.values().forEach(list -> list.sort(Comparator.comparingInt(WorkLogEntry::getRound)));

        List<Long> entryIds = new ArrayList<>();
        for (WorkLog log : logs) {
            List<WorkLogEntry> entries = entryMap.getOrDefault(log.getId(), List.of());
            if (!entries.isEmpty()) {
                entryIds.add(entries.get(0).getId());
            }
        }
        Map<Long, List<ImageVo>> firstImages = images(WorkLogAttachment.BIZ_TYPE, entryIds, true);

        List<RawRecord> rows = new ArrayList<>();
        for (WorkLog log : logs) {
            List<WorkLogEntry> entries = entryMap.getOrDefault(log.getId(), List.of());
            WorkLogEntry first = entries.isEmpty() ? null : entries.get(0);
            String content = first == null ? "" : nullToEmpty(first.getContent());
            List<ImageVo> images = first == null ? List.of()
                : firstImages.getOrDefault(first.getId(), List.of());
            boolean supervision = WorkLogRoles.KIND_SUPERVISION.equals(log.getKind());
            String categoryName = supervision ? "监理日志" : "施工日志";
            String kind = supervision ? CATEGORY_SUPERVISION : CATEGORY_CONSTRUCTION;
            String title = categoryName + " 第" + (log.getSerialNo() == null ? 0 : log.getSerialNo()) + "号";
            PrintRecordVo record = new PrintRecordVo(
                kind + ":" + log.getId(), kind, categoryName, log.getId(), title,
                WorkLogRoles.format(log.getLastSubmitAt()), content,
                nullToEmpty(log.getReporterName()), nullToEmpty(log.getStatus()),
                toInt(log.getTenderId()), tenderName(log.getTenderId()),
                nullToEmpty(log.getProType()), proTypeName(log.getProType()),
                log.getProTypeId(), proQuantityName(log.getProTypeId()),
                sumImages(entries, WorkLogAttachment.BIZ_TYPE), images);
            DocRecordVo document = new DocRecordVo(categoryName, title,
                nullToEmpty(log.getReporterName()), WorkLogRoles.format(log.getLastSubmitAt()),
                tenderName(log.getTenderId()), proTypeName(log.getProType()),
                proQuantityName(log.getProTypeId()), workLogEntries(entries, WorkLogAttachment.BIZ_TYPE));
            rows.add(new RawRecord(log.getLastSubmitAt() == null ? LocalDateTime.MIN : log.getLastSubmitAt(),
                record, document));
        }
        return rows;
    }

    private void applyScope(QueryWrapper<SupervisorNotice> wrapper, CurrentUser.Principal user, Long tenderId,
                            String proType, Long proTypeId) {
        applyScopeConditions(wrapper, user, tenderId, proType, proTypeId);
    }

    private void applyScopeForLog(QueryWrapper<WorkLog> wrapper, CurrentUser.Principal user, Long tenderId,
                                  String proType, Long proTypeId) {
        applyScopeConditions(wrapper, user, tenderId, proType, proTypeId);
    }

    private <T> void applyScopeConditions(QueryWrapper<T> wrapper, CurrentUser.Principal user, Long tenderId,
                                          String proType, Long proTypeId) {
        if (!user.canViewAll()) {
            // 非超管/业主强制限定在本人绑定标段，忽略前端传入的标段条件，避免越权
            Long scope = user.tenderId();
            if (scope == null) {
                wrapper.eq("tender_id", -1L);
            } else {
                wrapper.eq("tender_id", scope);
            }
        } else if (tenderId != null) {
            wrapper.eq("tender_id", tenderId);
        }
        if (proType != null && !proType.isBlank()) {
            wrapper.eq("pro_type", proType);
        }
        if (proTypeId != null) {
            wrapper.eq("pro_type_id", proTypeId);
        }
    }

    private List<DocEntryVo> noticeEntries(List<SupervisorNoticeEntry> entries, String bizType) {
        if (entries.isEmpty()) {
            return List.of();
        }
        List<Long> ids = entries.stream().map(SupervisorNoticeEntry::getId).toList();
        Map<Long, List<String>> names = fileNames(bizType, ids);
        List<DocEntryVo> result = new ArrayList<>();
        for (SupervisorNoticeEntry entry : entries) {
            result.add(new DocEntryVo(NoticeRoles.format(entry.getGmtCreate()),
                nullToEmpty(entry.getContent()), names.getOrDefault(entry.getId(), List.of())));
        }
        return result;
    }

    private List<DocEntryVo> workLogEntries(List<WorkLogEntry> entries, String bizType) {
        if (entries.isEmpty()) {
            return List.of();
        }
        List<Long> ids = entries.stream().map(WorkLogEntry::getId).toList();
        Map<Long, List<String>> names = fileNames(bizType, ids);
        List<DocEntryVo> result = new ArrayList<>();
        for (WorkLogEntry entry : entries) {
            result.add(new DocEntryVo(WorkLogRoles.format(entry.getGmtCreate()),
                nullToEmpty(entry.getContent()), names.getOrDefault(entry.getId(), List.of())));
        }
        return result;
    }

    private int sumImages(List<?> entries, String bizType) {
        List<Long> ids = new ArrayList<>();
        if (bizType.equals(NoticeAttachment.BIZ_TYPE)) {
            for (Object item : entries) {
                ids.add(((SupervisorNoticeEntry) item).getId());
            }
        } else {
            for (Object item : entries) {
                ids.add(((WorkLogEntry) item).getId());
            }
        }
        return fileNames(bizType, ids).values().stream().mapToInt(List::size).sum();
    }

    private Map<Long, List<String>> fileNames(String bizType, List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return mFileStorage.fileNamesByBusinessIds(bizType, ids);
    }

    private Map<Long, List<ImageVo>> images(String bizType, List<Long> entryIds, boolean withUrl) {
        Map<Long, List<String>> names = fileNames(bizType, entryIds);
        Map<Long, List<ImageVo>> result = new HashMap<>();
        names.forEach((id, list) -> result.put(id, list.stream()
            .map(name -> new ImageVo(name, "/file/download?fileName="
                + URLEncoder.encode(name, StandardCharsets.UTF_8))).toList()));
        return result;
    }

    private CurrentUser.Principal requireUser() {
        CurrentUser.Principal user = CurrentUser.get();
        if (user == null) {
            throw new BizException("登录状态已失效，请重新登录");
        }
        return user;
    }

    private String tenderName(Long tenderId) {
        if (tenderId == null) {
            return "";
        }
        Tender tender = mTenderMapper.selectById(tenderId);
        return tender == null ? "" : nullToEmpty(tender.getTenderName());
    }

    private String proTypeName(String proType) {
        if (proType == null || proType.isBlank()) {
            return "";
        }
        String name = mProjectTypeService.typeNames().get(proType);
        return name == null ? proType : name;
    }

    private String proQuantityName(Long proTypeId) {
        if (proTypeId == null) {
            return "";
        }
        ProjectType item = mProjectTypeMapper.selectById(proTypeId);
        return item == null ? "" : nullToEmpty(item.getName());
    }

    private String categoryName(String category) {
        if (CATEGORY_NOTICE.equals(category)) {
            return "监理通知单";
        }
        if (CATEGORY_SUPERVISION.equals(category)) {
            return "监理日志";
        }
        if (CATEGORY_CONSTRUCTION.equals(category)) {
            return "施工日志";
        }
        return "全部";
    }

    private int toInt(Long value) {
        return value == null ? 0 : value.intValue();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}

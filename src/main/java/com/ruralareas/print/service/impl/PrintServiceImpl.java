package com.ruralareas.print.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.print.service.PrintService;
import com.ruralareas.print.support.WordDocWriter;
import com.ruralareas.print.vo.PrintVos.DocEntryVo;
import com.ruralareas.print.vo.PrintVos.DocRecordVo;
import com.ruralareas.print.vo.PrintVos.ImageVo;
import com.ruralareas.print.vo.PrintVos.PrintQuery;
import com.ruralareas.print.vo.PrintVos.PrintRecordVo;
import com.ruralareas.security.CurrentUser;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 打印资料业务实现。
 *
 * <p>三类数据分别来自通知单表与日志表，按类别合并后统一按提交时间排序；
 * 图片通过 {@link FileStorage} 按业务 id 批量读取，避免逐条查询。
 * 支持按时间范围筛选，以及通过 {@code key=category:id} 只生成单条记录。
 * 数据可见范围复用各模块现有列表规则，不给业务表新增字段。
 *
 * @author AI-Generated
 */
@Service
public class PrintServiceImpl implements PrintService {

    private static final String CATEGORY_NOTICE = "notice";
    private static final String CATEGORY_SUPERVISION = "supervision";
    private static final String CATEGORY_CONSTRUCTION = "construction";
    private static final DateTimeFormatter TIME_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SupervisorNoticeMapper mNoticeMapper;
    private final SupervisorNoticeEntryMapper mNoticeEntryMapper;
    private final WorkLogMapper mWorkLogMapper;
    private final WorkLogEntryMapper mWorkLogEntryMapper;
    private final FileStorage mFileStorage;
    private final WordDocWriter mWordDocWriter;

    public PrintServiceImpl(SupervisorNoticeMapper noticeMapper,
                            SupervisorNoticeEntryMapper noticeEntryMapper,
                            WorkLogMapper workLogMapper,
                            WorkLogEntryMapper workLogEntryMapper,
                            FileStorage fileStorage,
                            WordDocWriter wordDocWriter) {
        mNoticeMapper = noticeMapper;
        mNoticeEntryMapper = noticeEntryMapper;
        mWorkLogMapper = workLogMapper;
        mWorkLogEntryMapper = workLogEntryMapper;
        mFileStorage = fileStorage;
        mWordDocWriter = wordDocWriter;
    }

    @Override
    public PageResult<PrintRecordVo> list(PrintQuery query, long pageNum, long pageSize) {
        List<RawRecord> rows = collect(query, false);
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
    public List<DocRecordVo> documents(PrintQuery query) {
        List<RawRecord> rows = collect(query, true);
        List<DocRecordVo> result = new ArrayList<>();
        for (RawRecord row : rows) {
            result.add(row.document());
        }
        return result;
    }

    @Override
    public byte[] word(PrintQuery query) throws IOException {
        String title = query.hasKey() ? "工程资料打印文档" : "工程资料打印汇编";
        return mWordDocWriter.write(title, description(query), documents(query));
    }

    @Override
    public String description(PrintQuery query) {
        StringBuilder text = new StringBuilder("类别：").append(categoryName(query.category()));
        if (!isBlank(query.startTime()) || !isBlank(query.endTime())) {
            text.append("，时间：")
                .append(isBlank(query.startTime()) ? "不限" : query.startTime())
                .append(" ~ ")
                .append(isBlank(query.endTime()) ? "不限" : query.endTime());
        }
        if (query.hasKey()) {
            text.append("，单条记录：").append(query.key());
        }
        return text.append("，生成时间：")
            .append(NoticeRoles.format(LocalDateTime.now())).toString();
    }

    /** 内部排序载体：time 用于时间正序，record 供列表，document 供 Word。 */
    private record RawRecord(LocalDateTime time, PrintRecordVo record, DocRecordVo document) {
    }

    private List<RawRecord> collect(PrintQuery query, boolean ascending) {
        CurrentUser.Principal user = requireUser();
        LocalDateTime start = parseTime(query.startTime(), false);
        LocalDateTime end = parseTime(query.endTime(), true);
        String keyCategory = null;
        Long keyId = null;
        if (query.hasKey()) {
            String[] parts = query.key().split(":", 2);
            if (parts.length != 2 || !isKnownCategory(parts[0])) {
                throw new BizException("无效的打印记录标识：" + query.key());
            }
            try {
                keyId = Long.valueOf(parts[1].trim());
            } catch (NumberFormatException ex) {
                throw new BizException("无效的打印记录标识：" + query.key());
            }
            keyCategory = parts[0];
        }

        List<RawRecord> rows = new ArrayList<>();
        boolean includeNotice = matchesCategory(query.category(), CATEGORY_NOTICE)
            && (keyId == null || CATEGORY_NOTICE.equals(keyCategory));
        boolean includeLogs = matchesCategory(query.category(), CATEGORY_SUPERVISION)
            || matchesCategory(query.category(), CATEGORY_CONSTRUCTION);
        if (includeNotice) {
            rows.addAll(collectNotices(user, start, end, keyId));
        }
        if (includeLogs && (keyId == null || !CATEGORY_NOTICE.equals(keyCategory))) {
            String logCategory = keyId == null || CATEGORY_NOTICE.equals(keyCategory)
                ? query.category() : keyCategory;
            rows.addAll(collectWorkLogs(user, logCategory, start, end, keyId));
        }
        if (keyId != null && rows.isEmpty()) {
            throw new BizException("记录不存在或当前账号无权查看");
        }
        rows.sort(Comparator.comparing(RawRecord::time));
        if (!ascending) {
            Collections.reverse(rows);
        }
        return rows;
    }

    private boolean matchesCategory(String category, String target) {
        return category == null || category.isBlank() || target.equals(category);
    }

    private boolean isKnownCategory(String category) {
        return CATEGORY_NOTICE.equals(category) || CATEGORY_SUPERVISION.equals(category)
            || CATEGORY_CONSTRUCTION.equals(category);
    }

    private List<RawRecord> collectNotices(CurrentUser.Principal user, LocalDateTime start,
                                           LocalDateTime end, Long onlyId) {
        // 超管可查看全部状态；其余角色复用通知单模块的可见状态规则。
        List<String> statuses = user.isSuperAdmin() ? null
            : NoticeRoles.visibleStatuses(user.roleId());
        if (statuses == null) {
            statuses = List.of(NoticeRoles.STATUS_PENDING, NoticeRoles.STATUS_REPLIED,
                NoticeRoles.STATUS_APPROVED, NoticeRoles.STATUS_REJECTED);
        }
        QueryWrapper<SupervisorNotice> wrapper = new QueryWrapper<>();
        wrapper.in("status", statuses);
        if (!user.canViewAll()) {
            if (user.tenderId() == null) {
                return List.of();
            }
            wrapper.eq("tender_id", user.tenderId());
        }
        applyTime(wrapper, start, end);
        if (onlyId != null) {
            wrapper.eq("id", onlyId);
        }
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
            for (SupervisorNoticeEntry entry : entryMap.getOrDefault(notice.getId(), List.of())) {
                entryIds.add(entry.getId());
            }
        }
        Map<Long, List<ImageVo>> entryImages = images(NoticeAttachment.BIZ_TYPE, entryIds);

        List<RawRecord> rows = new ArrayList<>();
        for (SupervisorNotice notice : notices) {
            List<SupervisorNoticeEntry> entries = entryMap.getOrDefault(notice.getId(), List.of());
            List<String> contents = new ArrayList<>();
            List<ImageVo> images = new ArrayList<>();
            for (SupervisorNoticeEntry entry : entries) {
                contents.add(entry.getContent());
                images.addAll(entryImages.getOrDefault(entry.getId(), List.of()));
            }
            PrintRecordVo record = new PrintRecordVo(
                CATEGORY_NOTICE + ":" + notice.getId(), CATEGORY_NOTICE, "监理通知单", notice.getId(),
                nullToEmpty(notice.getTitle()), NoticeRoles.format(notice.getLastSubmitAt()),
                joinContents(contents),
                nullToEmpty(notice.getIssuerName()), nullToEmpty(notice.getStatus()),
                0, "", "", "", null, "",
                sumImages(entries, NoticeAttachment.BIZ_TYPE), images);
            DocRecordVo document = new DocRecordVo("监理通知单", nullToEmpty(notice.getTitle()),
                nullToEmpty(notice.getIssuerName()), NoticeRoles.format(notice.getLastSubmitAt()),
                "", "", "", noticeEntries(entries, NoticeAttachment.BIZ_TYPE));
            rows.add(new RawRecord(notice.getLastSubmitAt() == null ? LocalDateTime.MIN
                : notice.getLastSubmitAt(), record, document));
        }
        return rows;
    }

    private List<RawRecord> collectWorkLogs(CurrentUser.Principal user, String category,
                                            LocalDateTime start, LocalDateTime end, Long onlyId) {
        QueryWrapper<WorkLog> wrapper = new QueryWrapper<>();
        if (CATEGORY_SUPERVISION.equals(category)) {
            wrapper.eq("kind", WorkLogRoles.KIND_SUPERVISION);
        } else if (CATEGORY_CONSTRUCTION.equals(category)) {
            wrapper.eq("kind", WorkLogRoles.KIND_CONSTRUCTION);
        }
        applyLogVisibility(wrapper, user);
        if (!user.canViewAll()) {
            if (user.tenderId() == null) {
                return List.of();
            }
            wrapper.eq("tender_id", user.tenderId());
        }
        applyTime(wrapper, start, end);
        if (onlyId != null) {
            wrapper.eq("id", onlyId);
        }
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
            for (WorkLogEntry entry : entryMap.getOrDefault(log.getId(), List.of())) {
                entryIds.add(entry.getId());
            }
        }
        Map<Long, List<ImageVo>> entryImages = images(WorkLogAttachment.BIZ_TYPE, entryIds);

        List<RawRecord> rows = new ArrayList<>();
        for (WorkLog log : logs) {
            List<WorkLogEntry> entries = entryMap.getOrDefault(log.getId(), List.of());
            List<String> contents = new ArrayList<>();
            List<ImageVo> images = new ArrayList<>();
            for (WorkLogEntry entry : entries) {
                contents.add(entry.getContent());
                images.addAll(entryImages.getOrDefault(entry.getId(), List.of()));
            }
            boolean supervision = WorkLogRoles.KIND_SUPERVISION.equals(log.getKind());
            String categoryName = supervision ? "监理日志" : "施工日志";
            String kind = supervision ? CATEGORY_SUPERVISION : CATEGORY_CONSTRUCTION;
            String title = categoryName + " 第" + (log.getSerialNo() == null ? 0 : log.getSerialNo()) + "号";
            PrintRecordVo record = new PrintRecordVo(
                kind + ":" + log.getId(), kind, categoryName, log.getId(), title,
                WorkLogRoles.format(log.getLastSubmitAt()), joinContents(contents),
                nullToEmpty(log.getReporterName()), nullToEmpty(log.getStatus()),
                0, "", "", "", null, "",
                sumImages(entries, WorkLogAttachment.BIZ_TYPE), images);
            DocRecordVo document = new DocRecordVo(categoryName, title,
                nullToEmpty(log.getReporterName()), WorkLogRoles.format(log.getLastSubmitAt()),
                "", "", "", workLogEntries(entries, WorkLogAttachment.BIZ_TYPE));
            rows.add(new RawRecord(log.getLastSubmitAt() == null ? LocalDateTime.MIN : log.getLastSubmitAt(),
                record, document));
        }
        return rows;
    }

    /** 与 WorkLogServiceImpl.applyVisibility 一致的数据可见范围。 */
    private void applyLogVisibility(QueryWrapper<WorkLog> wrapper, CurrentUser.Principal user) {
        if (user.isSuperAdmin()) {
            return;
        }
        long roleId = user.roleId() == null ? -1L : user.roleId();
        if (roleId == WorkLogRoles.ROLE_CONSTRUCTION) {
            wrapper.eq("reporter_id", user.userId()).eq("kind", WorkLogRoles.KIND_CONSTRUCTION);
        } else if (roleId == WorkLogRoles.ROLE_SUPERVISION) {
            wrapper.and(item -> item.eq("kind", WorkLogRoles.KIND_CONSTRUCTION)
                .or()
                .eq("kind", WorkLogRoles.KIND_SUPERVISION).eq("reporter_id", user.userId()));
        } else if (roleId == WorkLogRoles.ROLE_OWNER) {
            List<String> reviewKinds = WorkLogRoles.reviewKinds(roleId);
            wrapper.and(item -> {
                item.eq("status", WorkLogRoles.STATUS_APPROVED);
                if (!reviewKinds.isEmpty()) {
                    item.or(nested -> nested
                        .eq("status", WorkLogRoles.STATUS_PENDING)
                        .in("kind", reviewKinds));
                }
            });
        } else {
            throw new BizException("无权查看该日志");
        }
    }

    private <T> void applyTime(QueryWrapper<T> wrapper, LocalDateTime start, LocalDateTime end) {
        if (start != null) {
            wrapper.ge("last_submit_at", start);
        }
        if (end != null) {
            wrapper.le("last_submit_at", end);
        }
    }

    private LocalDateTime parseTime(String value, boolean endOfDay) {
        if (isBlank(value)) {
            return null;
        }
        String text = value.trim().replace('T', ' ');
        try {
            if (text.matches("\\d{4}-\\d{2}-\\d{2}")) {
                LocalDate date = LocalDate.parse(text);
                return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
            }
            if (text.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
                text = text + ":00";
            }
            return LocalDateTime.parse(text, TIME_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new BizException("时间格式不正确：" + value);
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

    private Map<Long, List<ImageVo>> images(String bizType, List<Long> entryIds) {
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

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /** 合并全部轮次内容，按轮次正序以分号连接，避免只展示首轮导致更新内容丢失。 */
    private String joinContents(List<String> contents) {
        List<String> parts = new ArrayList<>();
        for (String content : contents) {
            if (content != null && !content.isBlank()) {
                parts.add(content.trim());
            }
        }
        return String.join("；", parts);
    }
}

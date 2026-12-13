package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.entity.DailyPaper;
import com.ruralareas.entity.Notice;
import com.ruralareas.entity.Project;
import com.ruralareas.entity.ProjectProcess;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.SysUser;
import com.ruralareas.entity.Tender;
import com.ruralareas.entity.TenderData;
import com.ruralareas.entity.Video;
import com.ruralareas.mapper.DailyPaperMapper;
import com.ruralareas.mapper.NoticeMapper;
import com.ruralareas.mapper.ProjectMapper;
import com.ruralareas.mapper.ProjectProcessMapper;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.SysUserMapper;
import com.ruralareas.mapper.TenderDataMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.mapper.VideoMapper;
import com.ruralareas.service.DashboardService;
import com.ruralareas.support.ProcessItemDict;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.vo.DashboardVo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** 总览驾驶舱统计实现，所有统计均按 ScopeFilter 收窄到当前账号可见范围。 */
@Service
public class DashboardServiceImpl implements DashboardService {

  private static final DateTimeFormatter TIME_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final ProjectMapper projectMapper;
  private final TenderMapper tenderMapper;
  private final ProjectTypeMapper projectTypeMapper;
  private final ProjectProcessMapper processMapper;
  private final DailyPaperMapper dailyPaperMapper;
  private final NoticeMapper noticeMapper;
  private final VideoMapper videoMapper;
  private final TenderDataMapper tenderDataMapper;
  private final SysUserMapper userMapper;

  public DashboardServiceImpl(ProjectMapper projectMapper, TenderMapper tenderMapper,
      ProjectTypeMapper projectTypeMapper, ProjectProcessMapper processMapper,
      DailyPaperMapper dailyPaperMapper, NoticeMapper noticeMapper, VideoMapper videoMapper,
      TenderDataMapper tenderDataMapper, SysUserMapper userMapper) {
    this.projectMapper = projectMapper;
    this.tenderMapper = tenderMapper;
    this.projectTypeMapper = projectTypeMapper;
    this.processMapper = processMapper;
    this.dailyPaperMapper = dailyPaperMapper;
    this.noticeMapper = noticeMapper;
    this.videoMapper = videoMapper;
    this.tenderDataMapper = tenderDataMapper;
    this.userMapper = userMapper;
  }

  @Override
  public DashboardVo overview() {
    ScopeFilter.Scope scope = ScopeFilter.resolve(null, null);

    List<Project> projects = projectMapper.selectList(new QueryWrapper<Project>()
        .eq(scope.hasProject(), "id", scope.projectId())
        .orderByAsc("id"));
    List<Tender> tenders = tenderMapper.selectList(new QueryWrapper<Tender>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "id", scope.tenderId())
        .orderByAsc("id"));
    List<ProjectType> types = projectTypeMapper.selectList(new QueryWrapper<ProjectType>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "tender_id", scope.tenderId())
        .orderByAsc("id"));
    List<Long> typeIds = types.stream().map(ProjectType::getId).toList();
    List<ProjectProcess> processes = typeIds.isEmpty() ? List.of()
        : processMapper.selectList(new QueryWrapper<ProjectProcess>().in("pro_type_id", typeIds));

    DashboardVo vo = new DashboardVo();
    vo.setProjectCount(projectMapper.selectCount(
        new QueryWrapper<Project>().eq(scope.hasProject(), "id", scope.projectId())));
    vo.setTenderCount(tenderMapper.selectCount(new QueryWrapper<Tender>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "id", scope.tenderId())));
    vo.setQuantityCount(projectTypeMapper.selectCount(new QueryWrapper<ProjectType>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "tender_id", scope.tenderId())));
    vo.setAvgProgress(averagePercent(processes));
    vo.setProjectProgress(projectProgress(projects, types, processes));
    vo.setTenderProgress(tenderProgress(tenders, types, processes));
    vo.setTypeDistribution(typeDistribution(types));
    vo.setRecentActivities(recentActivities(scope, projects, tenders, types, typeIds, processes));
    vo.setTodos(todos(scope, typeIds, processes));
    return vo;
  }

  private List<DashboardVo.ProjectProgress> projectProgress(List<Project> projects,
      List<ProjectType> types, List<ProjectProcess> processes) {
    Map<Long, List<ProjectType>> typesByProject = types.stream()
        .collect(Collectors.groupingBy(ProjectType::getProjectId));
    Map<Long, List<ProjectProcess>> processesByType = processes.stream()
        .collect(Collectors.groupingBy(ProjectProcess::getProTypeId));
    List<DashboardVo.ProjectProgress> result = new ArrayList<>();
    for (Project project : projects) {
      List<ProjectType> projectTypes = typesByProject.getOrDefault(project.getId(), List.of());
      List<ProjectProcess> projectProcesses = new ArrayList<>();
      for (ProjectType type : projectTypes) {
        projectProcesses.addAll(processesByType.getOrDefault(type.getId(), List.of()));
      }
      result.add(new DashboardVo.ProjectProgress(project.getId(), project.getProjectName(),
          averagePercent(projectProcesses), projectTypes.size()));
    }
    result.sort(Comparator.comparingInt(DashboardVo.ProjectProgress::progress).reversed());
    return result;
  }

  /** 界面以标段为最高维度，进度排行按标段聚合 */
  private List<DashboardVo.TenderProgress> tenderProgress(List<Tender> tenders,
      List<ProjectType> types, List<ProjectProcess> processes) {
    Map<Long, List<ProjectType>> typesByTender = types.stream()
        .collect(Collectors.groupingBy(ProjectType::getTenderId));
    Map<Long, List<ProjectProcess>> processesByType = processes.stream()
        .collect(Collectors.groupingBy(ProjectProcess::getProTypeId));
    List<DashboardVo.TenderProgress> result = new ArrayList<>();
    for (Tender tender : tenders) {
      List<ProjectType> tenderTypes = typesByTender.getOrDefault(tender.getId(), List.of());
      List<ProjectProcess> tenderProcesses = new ArrayList<>();
      for (ProjectType type : tenderTypes) {
        tenderProcesses.addAll(processesByType.getOrDefault(type.getId(), List.of()));
      }
      result.add(new DashboardVo.TenderProgress(tender.getId(), tender.getTenderName(),
          averagePercent(tenderProcesses), tenderTypes.size()));
    }
    result.sort(Comparator.comparingInt(DashboardVo.TenderProgress::progress).reversed());
    return result;
  }

  private List<DashboardVo.TypeDistribution> typeDistribution(List<ProjectType> types) {
    Map<String, Long> counts = new LinkedHashMap<>();
    for (ProjectType type : types) {
      String key = type.getType() == null || type.getType().isBlank()
          ? ProcessItemDict.OTHER : type.getType().trim().toUpperCase();
      counts.merge(key, 1L, Long::sum);
    }
    List<DashboardVo.TypeDistribution> result = counts.entrySet().stream()
        .map(entry -> new DashboardVo.TypeDistribution(entry.getKey(),
            ProcessItemDict.typeNameOf(entry.getKey()), entry.getValue()))
        .collect(Collectors.toCollection(ArrayList::new));
    result.sort(Comparator.comparingLong(DashboardVo.TypeDistribution::count).reversed());
    return result;
  }

  private List<DashboardVo.RecentActivity> recentActivities(ScopeFilter.Scope scope,
      List<Project> projects, List<Tender> tenders, List<ProjectType> types, List<Long> typeIds,
      List<ProjectProcess> processes) {
    Map<Long, String> projectNames = projects.stream()
        .collect(Collectors.toMap(Project::getId, Project::getProjectName, (a, b) -> a));
    Map<Long, String> tenderNames = tenders.stream()
        .collect(Collectors.toMap(Tender::getId, Tender::getTenderName, (a, b) -> a));
    Map<Long, ProjectType> typeById = types.stream()
        .collect(Collectors.toMap(ProjectType::getId, type -> type, (a, b) -> a));

    List<ActivityDraft> drafts = new ArrayList<>();
    for (DailyPaper paper : dailyPaperMapper.selectList(new QueryWrapper<DailyPaper>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "tender_id", scope.tenderId())
        .orderByDesc("gmt_create").last(true, "LIMIT 8"))) {
      String title = "提交施工日报"
          + (paper.getContent() == null || paper.getContent().isBlank()
          ? "" : "：" + excerpt(paper.getContent(), 20));
      drafts.add(new ActivityDraft(paper.getId(), title, paper.getGmtCreate(), "日报",
          projectNames.get(paper.getProjectId()), tenderNames.get(paper.getTenderId())));
    }
    for (Notice notice : noticeMapper.selectList(new QueryWrapper<Notice>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "tender_id", scope.tenderId())
        .orderByDesc("gmt_create").last(true, "LIMIT 8"))) {
      String title = "发布通知单"
          + (notice.getNum() == null || notice.getNum().isBlank() ? "" : "（" + notice.getNum() + "）")
          + (notice.getType() == null || notice.getType().isBlank() ? "" : "：" + notice.getType());
      drafts.add(new ActivityDraft(notice.getId(), title, notice.getGmtCreate(), "通知",
          projectNames.get(notice.getProjectId()), tenderNames.get(notice.getTenderId())));
    }
    // 现场影音是全局模块，不挂项目/标段，无需按 scope 过滤
    for (Video video : videoMapper.selectList(new QueryWrapper<Video>()
        .orderByDesc("gmt_create").last(true, "LIMIT 8"))) {
      drafts.add(new ActivityDraft(video.getId(), "上传现场影音：" + video.getTitle(),
          video.getGmtCreate(), "影音", null, null));
    }
    if (!typeIds.isEmpty()) {
      for (ProjectProcess process : processMapper.selectList(new QueryWrapper<ProjectProcess>()
          .in("pro_type_id", typeIds)
          .orderByDesc("gmt_create").last(true, "LIMIT 8"))) {
        ProjectType type = typeById.get(process.getProTypeId());
        String title = "更新工程进度" + (type == null ? ""
            : "：" + ProcessItemDict.typeNameOf(type.getType()) + "「" + type.getName() + "」");
        drafts.add(new ActivityDraft(process.getId(), title, process.getGmtCreate(), "进度",
            type == null ? null : projectNames.get(type.getProjectId()),
            type == null ? null : tenderNames.get(type.getTenderId())));
      }
    }

    return drafts.stream()
        .filter(draft -> draft.time() != null)
        .sorted(Comparator.comparing(ActivityDraft::time).reversed())
        .limit(8)
        .map(draft -> new DashboardVo.RecentActivity(draft.id(), draft.title(),
            draft.time().format(TIME_FORMAT), draft.source(), draft.projectName(),
            draft.tenderName()))
        .toList();
  }

  private List<DashboardVo.Todo> todos(ScopeFilter.Scope scope, List<Long> typeIds,
      List<ProjectProcess> processes) {
    long noticeCount = noticeMapper.selectCount(new QueryWrapper<Notice>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "tender_id", scope.tenderId()));
    Set<Long> reportedTypeIds = processes.stream()
        .map(ProjectProcess::getProTypeId).collect(Collectors.toSet());
    long unReportedCount = typeIds.stream().filter(id -> !reportedTypeIds.contains(id)).count();
    long tenderDataCount = tenderDataMapper.selectCount(new QueryWrapper<TenderData>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "tender_id", scope.tenderId()));
    long disabledUserCount = userMapper.selectCount(new QueryWrapper<SysUser>()
        .eq("status", 0)
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "tender_id", scope.tenderId()));
    return List.of(
        new DashboardVo.Todo(1, "待处理通知单", "查看当前范围内的通知单", "notice", noticeCount),
        new DashboardVo.Todo(2, "待填报工程进度", "工程量尚未填报任何进度项", "progress", unReportedCount),
        new DashboardVo.Todo(3, "标段资料待查阅", "查看当前范围内的标段资料", "docs", tenderDataCount),
        new DashboardVo.Todo(4, "停用账号", "查看已停用的用户账号", "users", disabledUserCount));
  }

  private int averagePercent(List<ProjectProcess> processes) {
    BigDecimal sum = BigDecimal.ZERO;
    int count = 0;
    for (ProjectProcess process : processes) {
      if (process.getTotalNum() != null) {
        sum = sum.add(process.getTotalNum());
        count++;
      }
    }
    if (count == 0) {
      return 0;
    }
    int value = sum.divide(BigDecimal.valueOf(count), 0, RoundingMode.HALF_UP).intValue();
    return Math.max(0, Math.min(100, value));
  }

  private String excerpt(String text, int max) {
    String normalized = text.replaceAll("\\s+", " ").trim();
    return normalized.length() <= max ? normalized : normalized.substring(0, max) + "…";
  }

  private record ActivityDraft(Long id, String title, LocalDateTime time, String source,
      String projectName, String tenderName) {
  }
}

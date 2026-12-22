package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.common.BizException;
import com.ruralareas.dto.ApiDtos.ProjectRequest;
import com.ruralareas.dto.ApiDtos.ProjectUpdateRequest;
import com.ruralareas.dto.ApiDtos.TenderRequest;
import com.ruralareas.dto.ApiDtos.TenderUpdateRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.Project;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.Tender;
import com.ruralareas.mapper.ProjectMapper;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.service.ProjectService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.support.ProcessItemDict;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.vo.ProjectTreeVo;
import com.ruralareas.vo.ProjectTypeVo;
import com.ruralareas.vo.TenderTreeVo;
import com.ruralareas.vo.TenderVo;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectServiceImpl implements ProjectService {

  /** 后台兼容字段的隐藏归属名，界面永不展示。 */
  private static final String DEFAULT_OWNER_NAME = "系统默认归属";

  private final ProjectMapper projectMapper;
  private final TenderMapper tenderMapper;
  private final ProjectTypeMapper projectTypeMapper;
  private final FileStorage fileStorage;

  public ProjectServiceImpl(ProjectMapper projectMapper, TenderMapper tenderMapper,
      ProjectTypeMapper projectTypeMapper, FileStorage fileStorage) {
    this.projectMapper = projectMapper;
    this.tenderMapper = tenderMapper;
    this.projectTypeMapper = projectTypeMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public List<ProjectTreeVo> tree(Long requestedProjectId, Long requestedTenderId) {
    ScopeFilter.Scope scope = ScopeFilter.resolve(requestedProjectId, requestedTenderId);
    List<Project> projects = projectMapper.selectList(projectQuery(scope.projectId()));
    List<Tender> tenders = tenderMapper.selectList(tenderQuery(scope));
    List<ProjectType> types = projectTypeMapper.selectList(new QueryWrapper<ProjectType>()
        .in(!tenders.isEmpty(), "tender_id", tenders.stream().map(Tender::getId).toList())
        .orderByAsc("id"));
    List<ProjectTreeVo> result = new ArrayList<>();
    for (Project project : projects) {
      ProjectTreeVo projectVo = new ProjectTreeVo();
      BeanUtils.copyProperties(project, projectVo);
      List<TenderTreeVo> tenderVos = new ArrayList<>();
      for (Tender tender : tenders) {
        if (!project.getId().equals(tender.getProjectId())) {
          continue;
        }
        TenderTreeVo tenderVo = new TenderTreeVo();
        BeanUtils.copyProperties(tender, tenderVo);
        tenderVo.setDescription(tender.getTitle());
        List<ProjectTypeVo> typeVos = types.stream()
            .filter(type -> tender.getId().equals(type.getTenderId()))
            .map(this::toTypeVo).toList();
        tenderVo.setProjectTypeList(typeVos);
        tenderVos.add(tenderVo);
      }
      projectVo.setTenderList(tenderVos);
      result.add(projectVo);
    }
    return result;
  }

  @Override
  public List<ProjectTreeVo> simpleList() {
    ScopeFilter.Scope scope = ScopeFilter.resolve(null, null);
    return projectMapper.selectList(projectQuery(scope.projectId())).stream().map(project -> {
      ProjectTreeVo vo = new ProjectTreeVo();
      vo.setId(project.getId());
      vo.setProjectName(project.getProjectName());
      vo.setTenderList(List.of());
      return vo;
    }).toList();
  }

  @Override
  @Transactional
  public void addProject(ProjectRequest request) {
    CurrentUser.Principal principal = CurrentUser.get();
    if (principal == null || !principal.canManageUsers()) {
      throw new BizException("仅超级管理员或业主可新增项目区");
    }
    Project project = new Project();
    project.setProjectName(request.projectName());
    projectMapper.insert(project);
  }

  @Override
  @Transactional
  public void updateProject(ProjectUpdateRequest request) {
    Project project = requireProject(request.id());
    ScopeFilter.checkProjectId(project.getId());
    project.setProjectName(request.projectName());
    projectMapper.updateById(project);
  }

  @Override
  @Transactional
  public void deleteProject(Long id) {
    Project project = requireProject(id);
    ScopeFilter.checkProjectId(id);
    if (tenderMapper.selectCount(new QueryWrapper<Tender>().eq("project_id", id)) > 0) {
      throw new BizException("请先删除该项目区下的标段");
    }
    projectMapper.deleteById(project.getId());
  }

  @Override
  public List<TenderVo> tenders(Long requestedProjectId) {
    ScopeFilter.Scope scope = ScopeFilter.resolve(requestedProjectId, null);
    List<Tender> tenders = tenderMapper.selectList(tenderQuery(scope));
    List<ProjectType> types = projectTypeMapper.selectList(new QueryWrapper<ProjectType>()
        .in(!tenders.isEmpty(), "tender_id", tenders.stream().map(Tender::getId).toList())
        .orderByAsc("id"));
    return tenders.stream().map(tender -> {
      TenderVo vo = new TenderVo();
      BeanUtils.copyProperties(tender, vo);
      vo.setDescription(tender.getTitle());
      vo.setProjectTypeList(types.stream().filter(type -> tender.getId().equals(type.getTenderId()))
          .map(this::toTypeVo).toList());
      return vo;
    }).toList();
  }

  @Override
  @Transactional
  public void addTender(TenderRequest request) {
    // 标段已是最高业务维度：前端不再传归属，后端按需补一条隐藏的默认归属记录。
    Long projectId = request.projectId() != null ? request.projectId() : ensureDefaultProjectId();
    validateProject(projectId);
    Tender tender = new Tender();
    tender.setTenderName(request.tenderName());
    tender.setProjectId(projectId);
    tender.setCompany(request.company());
    tender.setLeader(request.leader());
    tender.setPhone(request.phone());
    // 标段描述复用已有 title 列，避免新增数据库列；对外 JSON 统一叫 description。
    tender.setTitle(request.description());
    tender.setCategory(request.category());
    tender.setCreditCode(request.creditCode());
    tender.setCompanyNature(request.companyNature());
    tender.setRegisteredAddress(request.registeredAddress());
    tender.setUnitLeader(request.unitLeader());
    tender.setUnitLeaderPhone(request.unitLeaderPhone());
    tenderMapper.insert(tender);
  }

  @Override
  @Transactional
  public void updateTender(TenderUpdateRequest request) {
    Tender tender = requireTender(request.id());
    ScopeFilter.checkTenderId(tender.getId());
    // 编辑时前端可能不带归属，保留原值，避免把已有标段改到默认归属上。
    Long projectId = request.projectId() != null ? request.projectId() : tender.getProjectId();
    validateProject(projectId);
    tender.setTenderName(request.tenderName());
    tender.setProjectId(projectId);
    tender.setCompany(request.company());
    tender.setLeader(request.leader());
    tender.setPhone(request.phone());
    // 标段描述已不在标段表单中展示，未传时保留库中原值。
    if (request.description() != null) {
      tender.setTitle(request.description());
    }
    tender.setCategory(request.category());
    tender.setCreditCode(request.creditCode());
    tender.setCompanyNature(request.companyNature());
    tender.setRegisteredAddress(request.registeredAddress());
    tender.setUnitLeader(request.unitLeader());
    tender.setUnitLeaderPhone(request.unitLeaderPhone());
    tenderMapper.updateById(tender);
  }

  /** 确保存在一条未删除的默认归属记录，仅供已有标段挂靠，不会在任何页面展示。 */
  private synchronized Long ensureDefaultProjectId() {
    List<Project> existing = projectMapper.selectList(new QueryWrapper<Project>()
        .eq("project_name", DEFAULT_OWNER_NAME));
    if (!existing.isEmpty()) {
      return existing.get(0).getId();
    }
    Project project = new Project();
    project.setProjectName(DEFAULT_OWNER_NAME);
    project.setIsDeleted(0);
    projectMapper.insert(project);
    return project.getId();
  }

  @Override
  @Transactional
  public void deleteTender(Long id) {
    Tender tender = requireTender(id);
    ScopeFilter.checkProjectId(tender.getProjectId());
    ScopeFilter.checkTenderId(id);
    if (projectTypeMapper.selectCount(new QueryWrapper<ProjectType>().eq("tender_id", id)) > 0) {
      throw new BizException("请先删除该标段下的工程量");
    }
    tenderMapper.deleteById(id);
  }

  private void validateProject(Long projectId) {
    ScopeFilter.checkProjectId(projectId);
    requireProject(projectId);
  }

  private Project requireProject(Long id) {
    Project project = projectMapper.selectById(id);
    if (project == null) {
      throw new BizException("项目区不存在");
    }
    return project;
  }

  private Tender requireTender(Long id) {
    Tender tender = tenderMapper.selectById(id);
    if (tender == null) {
      throw new BizException("标段不存在");
    }
    return tender;
  }

  private QueryWrapper<Project> projectQuery(Long projectId) {
    return new QueryWrapper<Project>().eq(projectId != null, "id", projectId).orderByAsc("id");
  }

  private QueryWrapper<Tender> tenderQuery(ScopeFilter.Scope scope) {
    return new QueryWrapper<Tender>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "id", scope.tenderId())
        .orderByAsc("id");
  }

  private ProjectTypeVo toTypeVo(ProjectType type) {
    ProjectTypeVo vo = new ProjectTypeVo();
    BeanUtils.copyProperties(type, vo);
    vo.setTypeName(ProcessItemDict.typeNameOf(type.getType()));
    vo.setEnvironmentImageList(fileStorage.fileNamesOf(FileAttachment.BIZ_PROJECT_TYPE_ENVIRONMENT, type.getId()));
    vo.setDrawingImageList(fileStorage.fileNamesOf(FileAttachment.BIZ_PROJECT_TYPE_DRAWING, type.getId()));
    vo.setRecheckReportList(fileStorage.fileNamesOf(FileAttachment.BIZ_PROJECT_TYPE_RECHECK, type.getId()));
    return vo;
  }
}

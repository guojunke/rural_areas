package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.common.BizException;
import com.ruralareas.dto.ApiDtos.ProjectTypeRequest;
import com.ruralareas.dto.ApiDtos.ProjectTypeUpdateRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.Project;
import com.ruralareas.entity.ProjectProcess;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.Tender;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.ProjectMapper;
import com.ruralareas.mapper.ProjectProcessMapper;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.service.ProjectTypeService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.support.ProcessItemDict;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.vo.PositionIconProjectVo;
import com.ruralareas.vo.PositionIconTenderVo;
import com.ruralareas.vo.PositionIconTypeVo;
import com.ruralareas.vo.ProjectTypeVo;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProjectTypeServiceImpl implements ProjectTypeService {

  private final ProjectTypeMapper projectTypeMapper;
  private final ProjectMapper projectMapper;
  private final TenderMapper tenderMapper;
  private final ProjectProcessMapper processMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public ProjectTypeServiceImpl(ProjectTypeMapper projectTypeMapper, ProjectMapper projectMapper,
      TenderMapper tenderMapper, ProjectProcessMapper processMapper,
      FileAttachmentMapper attachmentMapper, FileStorage fileStorage) {
    this.projectTypeMapper = projectTypeMapper;
    this.projectMapper = projectMapper;
    this.tenderMapper = tenderMapper;
    this.processMapper = processMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public Map<String, String> typeNames() {
    return ProcessItemDict.typeNames();
  }

  @Override
  public List<ProjectTypeVo> byTender(Long tenderId) {
    requireTender(tenderId);
    ScopeFilter.checkProjectId(tenderMapper.selectById(tenderId).getProjectId());
    ScopeFilter.checkTenderId(tenderId);
    return projectTypeMapper.selectList(new QueryWrapper<ProjectType>()
            .eq("tender_id", tenderId).orderByAsc("id"))
        .stream().map(this::toVo).toList();
  }

  @Override
  @Transactional
  public Long add(ProjectTypeRequest request) {
    ProjectType type = toEntity(request.type(), request.name(), request.standards(),
        request.quantity(), request.contractPrice(), request.description(),
        request.dimension(), request.longitude(), request.projectId(), request.tenderId());
    validate(type);
    projectTypeMapper.insert(type);
    return type.getId();
  }

  @Override
  @Transactional
  public void update(ProjectTypeUpdateRequest request) {
    ProjectType type = require(request.id());
    type.setType(request.type().trim().toUpperCase());
    type.setName(request.name());
    type.setStandards(request.standards());
    type.setQuantity(request.quantity());
    type.setContractPrice(request.contractPrice());
    type.setDescription(request.description());
    type.setDimension(request.dimension());
    type.setLongitude(request.longitude());
    type.setProjectId(request.projectId());
    type.setTenderId(request.tenderId());
    validate(type);
    projectTypeMapper.updateById(type);
  }

  @Override
  @Transactional
  public void delete(Long id) {
    ProjectType type = require(id);
    ScopeFilter.checkProjectId(type.getProjectId());
    ScopeFilter.checkTenderId(type.getTenderId());
    processMapper.delete(new QueryWrapper<ProjectProcess>().eq("pro_type_id", id));
    List<FileAttachment> attachments = attachmentMapper.selectList(new QueryWrapper<FileAttachment>()
        .in("business_type", imageBusinessTypes()).eq("business_id", id));
    attachmentMapper.delete(new QueryWrapper<FileAttachment>()
        .in("business_type", imageBusinessTypes()).eq("business_id", id));
    attachments.forEach(attachment -> fileStorage.deleteStored(attachment.getStoredPath()));
    projectTypeMapper.deleteById(id);
  }

  @Override
  public List<PositionIconProjectVo> positionIcons(Long projectId, Long tenderId, String type) {
    ScopeFilter.Scope scope = ScopeFilter.resolve(projectId, tenderId);
    List<Project> projects = projectMapper.selectList(new QueryWrapper<Project>()
        .eq(scope.hasProject(), "id", scope.projectId()).orderByAsc("id"));
    List<Tender> tenders = tenderMapper.selectList(new QueryWrapper<Tender>()
        .eq(scope.hasProject(), "project_id", scope.projectId())
        .eq(scope.hasTender(), "id", scope.tenderId()).orderByAsc("id"));
    List<ProjectType> types = projectTypeMapper.selectList(new QueryWrapper<ProjectType>()
        .eq(type != null && !type.isBlank(), "type", type)
        .in(!tenders.isEmpty(), "tender_id", tenders.stream().map(Tender::getId).toList())
        .orderByAsc("id"));
    List<PositionIconProjectVo> result = new ArrayList<>();
    for (Project project : projects) {
      PositionIconProjectVo projectVo = new PositionIconProjectVo();
      projectVo.setId(project.getId());
      projectVo.setProjectName(project.getProjectName());
      List<PositionIconTenderVo> tenderVos = new ArrayList<>();
      for (Tender tender : tenders) {
        if (!project.getId().equals(tender.getProjectId())) {
          continue;
        }
        List<ProjectType> tenderTypes = types.stream()
            .filter(item -> tender.getId().equals(item.getTenderId())).toList();
        if (tenderTypes.isEmpty()) {
          continue;
        }
        PositionIconTenderVo tenderVo = new PositionIconTenderVo();
        tenderVo.setTenderId(tender.getId());
        tenderVo.setTenderName(tender.getTenderName());
        List<PositionIconTypeVo> typeVos = new ArrayList<>();
        for (ProjectType item : tenderTypes) {
          PositionIconTypeVo typeVo = new PositionIconTypeVo();
          typeVo.setId(item.getId());
          typeVo.setName(item.getName());
          typeVo.setStandards(item.getStandards());
          typeVo.setType(item.getType());
          typeVo.setDimension(item.getDimension());
          typeVo.setLongitude(item.getLongitude());
          typeVo.setRoadIconList(fileStorage.fileNamesOf(FileAttachment.BIZ_PROJECT_TYPE_ICON, item.getId()));
          typeVos.add(typeVo);
        }
        tenderVo.setProjectTypePositionList(typeVos);
        tenderVos.add(tenderVo);
      }
      if (!tenderVos.isEmpty()) {
        projectVo.setTendersVoList(tenderVos);
        result.add(projectVo);
      }
    }
    return result;
  }

  @Override
  @Transactional
  public void uploadIcons(Long projectId, Long tenderId, Long proTypeId, MultipartFile[] files) {
    if (files == null || files.length == 0) {
      throw new BizException("请选择要上传的定位图片");
    }
    ProjectType type = require(proTypeId);
    ScopeFilter.checkProjectId(type.getProjectId());
    ScopeFilter.checkTenderId(type.getTenderId());
    if (projectId != null && !type.getProjectId().equals(projectId)) {
      throw new BizException("项目区与工程量不匹配");
    }
    if (tenderId != null && !type.getTenderId().equals(tenderId)) {
      throw new BizException("标段与工程量不匹配");
    }
    for (MultipartFile file : files) {
      fileStorage.attach(file, FileAttachment.BIZ_PROJECT_TYPE_ICON, proTypeId);
    }
  }

  @Override
  @Transactional
  public void uploadImages(Long proTypeId, String category, MultipartFile[] files) {
    if (files == null || files.length == 0) {
      throw new BizException("请选择要上传的文件");
    }
    ProjectType type = require(proTypeId);
    ScopeFilter.checkProjectId(type.getProjectId());
    ScopeFilter.checkTenderId(type.getTenderId());
    String businessType = imageBusinessType(category);
    for (MultipartFile file : files) {
      fileStorage.attach(file, businessType, proTypeId);
    }
  }

  @Override
  @Transactional
  public void deleteImage(Long proTypeId, String category, String fileName) {
    ProjectType type = require(proTypeId);
    ScopeFilter.checkProjectId(type.getProjectId());
    ScopeFilter.checkTenderId(type.getTenderId());
    String businessType = imageBusinessType(category);
    FileAttachment attachment = attachmentMapper.selectOne(new QueryWrapper<FileAttachment>()
        .eq("business_type", businessType)
        .eq("business_id", proTypeId)
        .eq("file_name", fileName)
        .orderByDesc("id")
        .last("LIMIT 1"));
    if (attachment == null) {
      throw new BizException("附件不存在");
    }
    attachmentMapper.deleteById(attachment.getId());
    fileStorage.deleteStored(attachment.getStoredPath());
  }

  /** category 只接受前端约定的 environment / drawing / recheck，避免外部传入任意 businessType。 */
  private String imageBusinessType(String category) {
    if ("environment".equalsIgnoreCase(category)) {
      return FileAttachment.BIZ_PROJECT_TYPE_ENVIRONMENT;
    }
    if ("drawing".equalsIgnoreCase(category)) {
      return FileAttachment.BIZ_PROJECT_TYPE_DRAWING;
    }
    if ("recheck".equalsIgnoreCase(category)) {
      return FileAttachment.BIZ_PROJECT_TYPE_RECHECK;
    }
    throw new BizException("未知附件类别");
  }

  private List<String> imageBusinessTypes() {
    return List.of(FileAttachment.BIZ_PROJECT_TYPE_ICON,
        FileAttachment.BIZ_PROJECT_TYPE_ENVIRONMENT,
        FileAttachment.BIZ_PROJECT_TYPE_DRAWING,
        FileAttachment.BIZ_PROJECT_TYPE_RECHECK);
  }

  @Override
  public ProjectType require(Long id) {
    ProjectType type = projectTypeMapper.selectById(id);
    if (type == null) {
      throw new BizException("工程量不存在");
    }
    return type;
  }

  private void validate(ProjectType type) {
    ScopeFilter.checkProjectId(type.getProjectId());
    ScopeFilter.checkTenderId(type.getTenderId());
    if (!ProcessItemDict.typeNames().containsKey(type.getType())) {
      throw new BizException("未知工程类型");
    }
    Project project = projectMapper.selectById(type.getProjectId());
    if (project == null) {
      throw new BizException("项目区不存在");
    }
    Tender tender = requireTender(type.getTenderId());
    if (!type.getProjectId().equals(tender.getProjectId())) {
      throw new BizException("标段不属于所选项目区");
    }
  }

  private Tender requireTender(Long id) {
    Tender tender = tenderMapper.selectById(id);
    if (tender == null) {
      throw new BizException("标段不存在");
    }
    return tender;
  }

  private ProjectType toEntity(String typeCode, String name, String standards, String quantity,
      java.math.BigDecimal price, String description, String dimension, String longitude,
      Long projectId, Long tenderId) {
    ProjectType type = new ProjectType();
    type.setType(typeCode.trim().toUpperCase());
    type.setName(name);
    type.setStandards(standards);
    type.setQuantity(quantity);
    type.setContractPrice(price);
    type.setDescription(description);
    type.setDimension(dimension);
    type.setLongitude(longitude);
    type.setProjectId(projectId);
    type.setTenderId(tenderId);
    return type;
  }

  private ProjectTypeVo toVo(ProjectType type) {
    ProjectTypeVo vo = new ProjectTypeVo();
    BeanUtils.copyProperties(type, vo);
    vo.setTypeName(ProcessItemDict.typeNameOf(type.getType()));
    vo.setEnvironmentImageList(fileStorage.fileNamesOf(FileAttachment.BIZ_PROJECT_TYPE_ENVIRONMENT, type.getId()));
    vo.setDrawingImageList(fileStorage.fileNamesOf(FileAttachment.BIZ_PROJECT_TYPE_DRAWING, type.getId()));
    vo.setRecheckReportList(fileStorage.fileNamesOf(FileAttachment.BIZ_PROJECT_TYPE_RECHECK, type.getId()));
    return vo;
  }
}

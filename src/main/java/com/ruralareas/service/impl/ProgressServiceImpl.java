package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruralareas.common.BizException;
import com.ruralareas.dto.ApiDtos.ProgressUpdateRequest;
import com.ruralareas.dto.ApiDtos.ProgressValueRequest;
import com.ruralareas.entity.Project;
import com.ruralareas.entity.ProjectProcess;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.Tender;
import com.ruralareas.mapper.ProjectMapper;
import com.ruralareas.mapper.ProjectProcessMapper;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.service.ProgressService;
import com.ruralareas.support.ProcessItemDict;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.vo.DetailProcessVo;
import com.ruralareas.vo.ProcessValueItemVo;
import com.ruralareas.vo.ProcessValueVo;
import com.ruralareas.vo.ProgressGroupVo;
import com.ruralareas.vo.ProgressItemVo;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgressServiceImpl implements ProgressService {

  private final ProjectTypeMapper projectTypeMapper;
  private final ProjectProcessMapper processMapper;
  private final ProjectMapper projectMapper;
  private final TenderMapper tenderMapper;

  public ProgressServiceImpl(ProjectTypeMapper projectTypeMapper, ProjectProcessMapper processMapper,
      ProjectMapper projectMapper, TenderMapper tenderMapper) {
    this.projectTypeMapper = projectTypeMapper;
    this.processMapper = processMapper;
    this.projectMapper = projectMapper;
    this.tenderMapper = tenderMapper;
  }

  @Override
  public Map<String, Object> dictionary(String type) {
    if (!ProcessItemDict.isKnown(type)) {
      throw new BizException("未知工程类型");
    }
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("processName", ProcessItemDict.processNameOf(type));
    result.put("items", dictionaryItems(type));
    return result;
  }

  @Override
  public List<ProcessValueItemVo> dictionaryItems(String type) {
    return ProcessItemDict.itemsOf(type).stream()
        .map(item -> new ProcessValueItemVo(item.key(), item.label(), item.unit())).toList();
  }

  @Override
  public List<ProgressGroupVo> tenderProgress(Long projectId, Long tenderId, String type) {
    if (projectId == null || tenderId == null) {
      throw new BizException("项目区（projectId）和标段（tenderId）不能为空");
    }
    ScopeFilter.Scope scope = ScopeFilter.resolve(projectId, tenderId);
    Project project = projectMapper.selectById(scope.projectId());
    Tender tender = tenderMapper.selectById(scope.tenderId());
    if (project == null || tender == null || !project.getId().equals(tender.getProjectId())) {
      return List.of();
    }
    if (type != null && !type.isBlank() && !ProcessItemDict.isKnown(type)) {
      throw new BizException("未知工程类型");
    }
    // 先归一化再传给 eq：condition 为 false 时 MyBatis-Plus 仍会计算 value 实参，
    // 直接写 type.trim() 会在 type 为 null（不选工程类型）时抛 NPE。
    String typeCode = type == null || type.isBlank() ? null : type.trim().toUpperCase();
    List<ProjectType> types = projectTypeMapper.selectList(new QueryWrapper<ProjectType>()
        .eq("tender_id", tender.getId())
        .eq(typeCode != null, "type", typeCode)
        .orderByAsc("id"));
    if (types.isEmpty()) {
      return List.of();
    }
    List<ProjectProcess> values = processMapper.selectList(new QueryWrapper<ProjectProcess>()
        .in("pro_type_id", types.stream().map(ProjectType::getId).toList()));
    Map<Long, Map<String, ProjectProcess>> byType = new LinkedHashMap<>();
    for (ProjectProcess value : values) {
      byType.computeIfAbsent(value.getProTypeId(), key -> new LinkedHashMap<>())
          .put(value.getItemKey(), value);
    }
    Map<String, ProgressGroupVo> groups = new LinkedHashMap<>();
    for (ProjectType item : types) {
      ProgressGroupVo group = groups.computeIfAbsent(item.getType(), key -> {
        ProgressGroupVo vo = new ProgressGroupVo();
        vo.setName(ProcessItemDict.typeNameOf(key));
        vo.setType(key);
        vo.setProjectTypes(new ArrayList<>());
        return vo;
      });
      ProgressItemVo row = new ProgressItemVo();
      row.setProjectName(project.getProjectName());
      row.setTenderName(tender.getTenderName());
      row.setName(item.getName());
      row.setStandards(item.getStandards());
      row.setType(item.getType());
      row.setTypeName(ProcessItemDict.typeNameOf(item.getType()));
      DetailProcessVo detail = new DetailProcessVo();
      detail.setId(item.getId());
      detail.setProTypeId(item.getId());
      Map<String, ProjectProcess> saved = byType.getOrDefault(item.getId(), Map.of());
      List<ProcessValueVo> itemValues = new ArrayList<>();
      for (ProcessItemDict.ProcessItem dict : ProcessItemDict.itemsOf(item.getType())) {
        ProjectProcess value = saved.get(dict.key());
        ProcessValueVo valueVo = new ProcessValueVo();
        valueVo.setKey(dict.key());
        valueVo.setLabel(dict.label());
        valueVo.setUnit(dict.unit());
        valueVo.setDayNum(value == null ? null : value.getDayNum());
        valueVo.setTotalNum(value == null ? null : value.getTotalNum());
        itemValues.add(valueVo);
      }
      detail.setItems(itemValues);
      row.setDetailProcess(detail);
      group.getProjectTypes().add(row);
    }
    return new ArrayList<>(groups.values());
  }

  @Override
  @Transactional
  public void update(ProgressUpdateRequest request) {
    ProjectType type = projectTypeMapper.selectById(request.proTypeId());
    if (type == null) {
      throw new BizException("工程量不存在");
    }
    ScopeFilter.checkProjectId(type.getProjectId());
    ScopeFilter.checkTenderId(type.getTenderId());
    Map<String, ProcessItemDict.ProcessItem> allowed = new LinkedHashMap<>();
    ProcessItemDict.itemsOf(type.getType())
        .forEach(item -> allowed.put(item.key(), item));
    for (ProgressValueRequest value : request.items()) {
      ProcessItemDict.ProcessItem dict = allowed.get(value.key());
      if (dict == null) {
        throw new BizException("该工程类型不存在进度项：" + value.key());
      }
      BigDecimal dayNum = value.dayNum() == null ? BigDecimal.ZERO : value.dayNum();
      validatePercent(dayNum);
      ProjectProcess entity = processMapper.selectOne(new QueryWrapper<ProjectProcess>()
          .eq("pro_type_id", type.getId()).eq("item_key", value.key()));
      if (entity == null) {
        ProjectProcess insert = new ProjectProcess();
        insert.setProTypeId(type.getId());
        insert.setItemKey(value.key());
        insert.setDayNum(dayNum);
        insert.setTotalNum(dayNum);
        insert.setUnit(dict.unit());
        try {
          processMapper.insert(insert);
        } catch (DuplicateKeyException ex) {
          // 并发插入撞 uk_protype_item 唯一键：不重试，交由前端重新提交
          throw new BizException("进度保存冲突，请重试");
        }
      } else {
        // 数据库端原子累加，并把「累计不超过 100」放进更新条件，避免并发丢失更新
        int rows = processMapper.update(null, new UpdateWrapper<ProjectProcess>()
            .set("day_num", dayNum)
            .set("unit", dict.unit())
            .setSql("total_num = total_num + {0}", dayNum)
            .eq("id", entity.getId())
            .apply(true, "total_num + {0} <= 100", dayNum));
        if (rows == 0) {
          throw new BizException("「" + dict.label() + "」昨日进度不能超过剩余进度");
        }
      }
    }
  }

  private void validatePercent(BigDecimal value) {
    if (value != null && (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0)) {
      throw new BizException("进度值必须在 0 到 100 之间");
    }
  }
}

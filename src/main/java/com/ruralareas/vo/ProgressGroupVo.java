package com.ruralareas.vo;

import java.util.List;

/**
 * /api/progress/getTenderProgressList 的第一层：按工程类型分组（2.5）。
 *
 * <p>pc 把 9 类工程的进度项硬编码在前端，本系统按 ProcessItemDict 分组后返回，
 * name 为类型中文名（井/路/桥…），与 typeName 同义，保留两个键以兼容 pc 的渲染写法。
 */
public class ProgressGroupVo {

  /** 工程类型中文名。 */
  private String name;

  /** 工程类型枚举码。 */
  private String type;

  private List<ProgressItemVo> projectTypes;

  public ProgressGroupVo() {
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public List<ProgressItemVo> getProjectTypes() {
    return projectTypes;
  }

  public void setProjectTypes(List<ProgressItemVo> projectTypes) {
    this.projectTypes = projectTypes;
  }
}

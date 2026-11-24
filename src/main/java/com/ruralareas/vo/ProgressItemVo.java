package com.ruralareas.vo;

/**
 * ProgressGroupVo.projectTypes 的元素，即一个工程量行（2.5）。
 *
 * <p>projectName / tenderName 是 JOIN 出来的冗余列，pc 的进度页直接在行上显示它们。
 */
public class ProgressItemVo {

  private String projectName;

  private String tenderName;

  /** 工程名称，来自 project_type.name。 */
  private String name;

  /** 规格/宽度。 */
  private String standards;

  /** 工程类型枚举码。 */
  private String type;

  /** 工程类型中文名。 */
  private String typeName;

  /** 该工程量的进度明细。 */
  private DetailProcessVo detailProcess;

  public ProgressItemVo() {
  }

  public String getProjectName() {
    return projectName;
  }

  public void setProjectName(String projectName) {
    this.projectName = projectName;
  }

  public String getTenderName() {
    return tenderName;
  }

  public void setTenderName(String tenderName) {
    this.tenderName = tenderName;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getStandards() {
    return standards;
  }

  public void setStandards(String standards) {
    this.standards = standards;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public String getTypeName() {
    return typeName;
  }

  public void setTypeName(String typeName) {
    this.typeName = typeName;
  }

  public DetailProcessVo getDetailProcess() {
    return detailProcess;
  }

  public void setDetailProcess(DetailProcessVo detailProcess) {
    this.detailProcess = detailProcess;
  }
}

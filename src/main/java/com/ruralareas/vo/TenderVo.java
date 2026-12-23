package com.ruralareas.vo;

import java.util.List;

/**
 * /api/tender/getTendersList 的扁平行（2.3），同时带上下挂的工程量列表，
 * 供标段管理页一次渲染 标段 → 工程量 两级。
 */
public class TenderVo {

  private Long id;

  private String tenderName;

  /** 所属项目区，pc 的 proId 已统一为 projectId。 */
  private Long projectId;

  /** 中标单位。 */
  private String company;

  private String leader;

  private String phone;

  private String standards;

  private String title;

  /** 标段类别。 */
  private String category;

  /** 统一社会信用代码。 */
  private String creditCode;

  /** 单位性质。 */
  private String companyNature;

  /** 单位注册地址。 */
  private String registeredAddress;

  /** 单位负责人。 */
  private String unitLeader;

  /** 单位负责人联系方式。 */
  private String unitLeaderPhone;

  /** 标段描述：落库复用 title 列，对外 JSON 使用 description。 */
  private String description;

  private List<ProjectTypeVo> projectTypeList;

  public TenderVo() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getTenderName() {
    return tenderName;
  }

  public void setTenderName(String tenderName) {
    this.tenderName = tenderName;
  }

  public Long getProjectId() {
    return projectId;
  }

  public void setProjectId(Long projectId) {
    this.projectId = projectId;
  }

  public String getCompany() {
    return company;
  }

  public void setCompany(String company) {
    this.company = company;
  }

  public String getLeader() {
    return leader;
  }

  public void setLeader(String leader) {
    this.leader = leader;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public String getStandards() {
    return standards;
  }

  public void setStandards(String standards) {
    this.standards = standards;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getCategory() {
    return category;
  }

  public void setCategory(String category) {
    this.category = category;
  }

  public String getCreditCode() {
    return creditCode;
  }

  public void setCreditCode(String creditCode) {
    this.creditCode = creditCode;
  }

  public String getCompanyNature() {
    return companyNature;
  }

  public void setCompanyNature(String companyNature) {
    this.companyNature = companyNature;
  }

  public String getRegisteredAddress() {
    return registeredAddress;
  }

  public void setRegisteredAddress(String registeredAddress) {
    this.registeredAddress = registeredAddress;
  }

  public String getUnitLeader() {
    return unitLeader;
  }

  public void setUnitLeader(String unitLeader) {
    this.unitLeader = unitLeader;
  }

  public String getUnitLeaderPhone() {
    return unitLeaderPhone;
  }

  public void setUnitLeaderPhone(String unitLeaderPhone) {
    this.unitLeaderPhone = unitLeaderPhone;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public List<ProjectTypeVo> getProjectTypeList() {
    return projectTypeList;
  }

  public void setProjectTypeList(List<ProjectTypeVo> projectTypeList) {
    this.projectTypeList = projectTypeList;
  }
}

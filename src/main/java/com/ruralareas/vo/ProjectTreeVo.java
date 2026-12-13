package com.ruralareas.vo;

import java.util.List;

/**
 * 项目区树节点，2.2 /api/project/getBackendProjectIndex 的 data 即本类型的数组，
 * 一次返回 项目区 → 标段 → 工程量 整棵树供工程量管理页渲染。
 */
public class ProjectTreeVo {

  private Long id;

  private String projectName;

  private String standards;

  /** 描述。 */
  private String title;

  /** 中标公司。 */
  private String company;

  private String leader;

  private String phone;

  /** 该项目区下的标段，取代 pc 拼写错误的 tanderProjectTypeList 外层键。 */
  private List<TenderTreeVo> tenderList;

  public ProjectTreeVo() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getProjectName() {
    return projectName;
  }

  public void setProjectName(String projectName) {
    this.projectName = projectName;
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

  public List<TenderTreeVo> getTenderList() {
    return tenderList;
  }

  public void setTenderList(List<TenderTreeVo> tenderList) {
    this.tenderList = tenderList;
  }
}

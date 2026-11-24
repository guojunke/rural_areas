package com.ruralareas.vo;

import java.util.List;

/**
 * /api/projectType/getPositionIconList 的第二层（标段）。
 *
 * <p>pc 用 tendersId 作键名，本系统按契约 1.4 统一为 tenderId。
 */
public class PositionIconTenderVo {

  private Long tenderId;

  private String tenderName;

  /** 该标段下带定位图标的工程量。 */
  private List<PositionIconTypeVo> projectTypePositionList;

  public PositionIconTenderVo() {
  }

  public Long getTenderId() {
    return tenderId;
  }

  public void setTenderId(Long tenderId) {
    this.tenderId = tenderId;
  }

  public String getTenderName() {
    return tenderName;
  }

  public void setTenderName(String tenderName) {
    this.tenderName = tenderName;
  }

  public List<PositionIconTypeVo> getProjectTypePositionList() {
    return projectTypePositionList;
  }

  public void setProjectTypePositionList(List<PositionIconTypeVo> projectTypePositionList) {
    this.projectTypePositionList = projectTypePositionList;
  }
}

package com.ruralareas.vo;

import java.util.List;

/**
 * /api/projectType/getPositionIconList 的第一层（项目区），见契约 2.4。
 *
 * <p>外层键 tendersVoList 沿用 pc 的命名，只把内层拼写错误的 tendersId 改成 tenderId。
 */
public class PositionIconProjectVo {

  private Long id;

  private String projectName;

  private List<PositionIconTenderVo> tendersVoList;

  public PositionIconProjectVo() {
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

  public List<PositionIconTenderVo> getTendersVoList() {
    return tendersVoList;
  }

  public void setTendersVoList(List<PositionIconTenderVo> tendersVoList) {
    this.tendersVoList = tendersVoList;
  }
}

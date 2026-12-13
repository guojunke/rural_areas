package com.ruralareas.vo;

import java.util.List;

/**
 * 一个工程量的进度明细（2.5 的 detailProcess）。
 *
 * <p>id 取 project_type.id：pc 前端把 detailProcess.id 当工程量主键用，保持一致；
 * proTypeId 是同一个值的显式命名，便于前端直接把它作为 /api/progress/update 的 proTypeId 提交。
 * 进度明细自身的 project_process.id 不下发，保存时按 (proTypeId, itemKey) 定位。
 */
public class DetailProcessVo {

  /** project_type.id。 */
  private Long id;

  /** 工程量 id，列 pro_type_id。 */
  private Long proTypeId;

  private List<ProcessValueVo> items;

  public DetailProcessVo() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Long getProTypeId() {
    return proTypeId;
  }

  public void setProTypeId(Long proTypeId) {
    this.proTypeId = proTypeId;
  }

  public List<ProcessValueVo> getItems() {
    return items;
  }

  public void setItems(List<ProcessValueVo> items) {
    this.items = items;
  }
}

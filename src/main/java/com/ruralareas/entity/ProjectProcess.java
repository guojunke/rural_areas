package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 工程进度明细 project_process：一个工程量 x 一个进度项 = 一行（uk_protype_item）。
 *
 * <p>itemKey 对应 pc 的 newKey 去掉 New 后缀，如 borehole / packing / roadbed。
 * 本表无逻辑删除列，重复保存按 (proTypeId, itemKey) 覆盖。
 */
@TableName("project_process")
public class ProjectProcess {

  @TableId(type = IdType.AUTO)
  private Long id;

  /** 工程量 id，列 pro_type_id。 */
  @TableField("pro_type_id")
  private Long proTypeId;

  /** 进度项 key。 */
  @TableField("item_key")
  private String itemKey;

  /** 昨日进度。 */
  private BigDecimal dayNum;

  /** 累计进度。 */
  private BigDecimal totalNum;

  private String unit;

  private LocalDateTime gmtCreate;

  private LocalDateTime gmtModified;

  public ProjectProcess() {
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

  public String getItemKey() {
    return itemKey;
  }

  public void setItemKey(String itemKey) {
    this.itemKey = itemKey;
  }

  public BigDecimal getDayNum() {
    return dayNum;
  }

  public void setDayNum(BigDecimal dayNum) {
    this.dayNum = dayNum;
  }

  public BigDecimal getTotalNum() {
    return totalNum;
  }

  public void setTotalNum(BigDecimal totalNum) {
    this.totalNum = totalNum;
  }

  public String getUnit() {
    return unit;
  }

  public void setUnit(String unit) {
    this.unit = unit;
  }

  public LocalDateTime getGmtCreate() {
    return gmtCreate;
  }

  public void setGmtCreate(LocalDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
  }

  public LocalDateTime getGmtModified() {
    return gmtModified;
  }

  public void setGmtModified(LocalDateTime gmtModified) {
    this.gmtModified = gmtModified;
  }
}

package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 工程量 project_type，层级最内层（挂在标段下）。
 *
 * <p>pc 用 MySQL 保留字 desc 存描述，本表列名与对外 JSON 字段统一为 description。
 * quantity 保持字符串：pc 的数量/长度是自由文本输入，不做数值校验。
 */
@TableName("project_type")
public class ProjectType {

  @TableId(type = IdType.AUTO)
  private Long id;

  private Long projectId;

  private Long tenderId;

  /** 工程类型枚举码 WELL/ROAD/BRIDGE/DAM/POOL/GREEN/ELEC/SMART/OTHER。 */
  private String type;

  /** 工程名称。 */
  private String name;

  /** 规格/宽度。 */
  private String standards;

  /** 数量/长度，自由文本。 */
  private String quantity;

  /** 综合单价（元）。 */
  private BigDecimal contractPrice;

  /** 描述，取代保留字 desc。 */
  @TableField("description")
  private String description;

  /** 经度，沿用 pc 列名 dimension。 */
  private String dimension;

  /** 纬度，沿用 pc 列名 longitude。 */
  private String longitude;

  /** 道路定位图标文件名。 */
  private String roadIcon;

  /** 绿化定位图标文件名。 */
  private String greenIcon;

  private LocalDateTime gmtCreate;

  private LocalDateTime gmtModified;

  @TableLogic
  @TableField("is_deleted")
  private Integer isDeleted;

  public ProjectType() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Long getProjectId() {
    return projectId;
  }

  public void setProjectId(Long projectId) {
    this.projectId = projectId;
  }

  public Long getTenderId() {
    return tenderId;
  }

  public void setTenderId(Long tenderId) {
    this.tenderId = tenderId;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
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

  public String getQuantity() {
    return quantity;
  }

  public void setQuantity(String quantity) {
    this.quantity = quantity;
  }

  public BigDecimal getContractPrice() {
    return contractPrice;
  }

  public void setContractPrice(BigDecimal contractPrice) {
    this.contractPrice = contractPrice;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getDimension() {
    return dimension;
  }

  public void setDimension(String dimension) {
    this.dimension = dimension;
  }

  public String getLongitude() {
    return longitude;
  }

  public void setLongitude(String longitude) {
    this.longitude = longitude;
  }

  public String getRoadIcon() {
    return roadIcon;
  }

  public void setRoadIcon(String roadIcon) {
    this.roadIcon = roadIcon;
  }

  public String getGreenIcon() {
    return greenIcon;
  }

  public void setGreenIcon(String greenIcon) {
    this.greenIcon = greenIcon;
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

  public Integer getIsDeleted() {
    return isDeleted;
  }

  public void setIsDeleted(Integer isDeleted) {
    this.isDeleted = isDeleted;
  }
}

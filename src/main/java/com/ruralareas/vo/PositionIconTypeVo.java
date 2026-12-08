package com.ruralareas.vo;

import java.util.List;

/**
 * /api/projectType/getPositionIconList 的第三层（工程量 + 定位图标），即
 * PositionIconTenderVo.projectTypePositionList 的元素，字段为 {id, name, standards, type, roadIconList}。
 *
 * <p>id 即 project_type.id；roadIconList 来自 file_attachment
 * （businessType=project_type_icon、businessId=project_type.id），由 service 填充，SQL 不返回。
 * 前端把文件名拼到 /file/download?fileName= 上渲染图标。
 */
public class PositionIconTypeVo {

  /** project_type.id。 */
  private Long id;

  /** 工程名称。 */
  private String name;

  /** 规格/宽度。 */
  private String standards;

  /** 工程类型枚举码。 */
  private String type;

  /** 定位图标文件名列表。 */
  private List<String> roadIconList;

  /** 经度，沿用旧系统列名 dimension。 */
  private String dimension;

  /** 纬度，沿用旧系统列名 longitude。 */
  private String longitude;

  public PositionIconTypeVo() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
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

  public List<String> getRoadIconList() {
    return roadIconList;
  }

  public void setRoadIconList(List<String> roadIconList) {
    this.roadIconList = roadIconList;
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
}

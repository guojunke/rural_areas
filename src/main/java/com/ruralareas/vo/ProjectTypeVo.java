package com.ruralareas.vo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 工程量的扁平展示行，出现在 2.2 工程量树、2.3 标段列表、2.4 getByTenderId 与 2.5 进度分组中。
 *
 * <p>description 取代 pc 的 desc（MySQL 保留字）；typeName 由 ProcessItemDict 用 type 反查填充。
 */
public class ProjectTypeVo {

  private Long id;

  /** 工程名称。 */
  private String name;

  /** 规格/宽度。 */
  private String standards;

  /** 描述，列名与 JSON 字段同为 description。 */
  private String description;

  /** 数量/长度，自由文本。 */
  private String quantity;

  /** 综合单价（元）。 */
  private BigDecimal contractPrice;

  /** 工程类型枚举码。 */
  private String type;

  /** 工程类型中文名，由 type 反查。 */
  private String typeName;

  /** 环境图片文件名列表，支持多张。 */
  private List<String> environmentImageList = new ArrayList<>();

  /** 图纸图片文件名列表，支持多张。 */
  private List<String> drawingImageList = new ArrayList<>();

  /** 复验报告附件文件名列表，支持文件与图片。 */
  private List<String> recheckReportList = new ArrayList<>();

  /** 经度，沿用旧系统列名 dimension。 */
  private String dimension;

  /** 纬度，沿用旧系统列名 longitude。 */
  private String longitude;

  public ProjectTypeVo() {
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

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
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

  public List<String> getEnvironmentImageList() {
    return environmentImageList;
  }

  public void setEnvironmentImageList(List<String> environmentImageList) {
    this.environmentImageList = environmentImageList;
  }

  public List<String> getDrawingImageList() {
    return drawingImageList;
  }

  public void setDrawingImageList(List<String> drawingImageList) {
    this.drawingImageList = drawingImageList;
  }

  public List<String> getRecheckReportList() {
    return recheckReportList;
  }

  public void setRecheckReportList(List<String> recheckReportList) {
    this.recheckReportList = recheckReportList;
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

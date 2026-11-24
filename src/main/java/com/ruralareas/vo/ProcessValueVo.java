package com.ruralareas.vo;

import java.math.BigDecimal;

/**
 * 单个进度项的当前值（2.5 的 items 元素）。
 *
 * <p>dayNum 为昨日进度、totalNum 为累计进度，对应 pc 的 xNew / xOld。
 * 未填过的项由 service 用字典补齐，dayNum / totalNum 为 null（pc 直接显示 undefined，本系统留空）。
 */
public class ProcessValueVo {

  /** 进度项 key，即 pc 的 newKey 去掉 New 后缀。 */
  private String key;

  /** 进度项中文名。 */
  private String label;

  /** 昨日进度。 */
  private BigDecimal dayNum;

  /** 累计进度。 */
  private BigDecimal totalNum;

  /** 展示单位，字典未定义时可为 null。 */
  private String unit;

  public ProcessValueVo() {
  }

  public String getKey() {
    return key;
  }

  public void setKey(String key) {
    this.key = key;
  }

  public String getLabel() {
    return label;
  }

  public void setLabel(String label) {
    this.label = label;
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
}

package com.ruralareas.vo;

/**
 * /api/progress/getProcessItems 的 items 元素：字典项，不含进度值。
 *
 * <p>与 ProcessValueVo 的区别只在于本类型是“字典”（无 dayNum/totalNum），
 * 供前端动态渲染表单；提交时按 {proTypeId, items:[{key, dayNum, totalNum}]} 回传。
 */
public class ProcessValueItemVo {

  /** 进度项 key。 */
  private String key;

  /** 进度项中文名。 */
  private String label;

  /** 展示单位，字典未定义时可为 null。 */
  private String unit;

  public ProcessValueItemVo() {
  }

  public ProcessValueItemVo(String key, String label, String unit) {
    this.key = key;
    this.label = label;
    this.unit = unit;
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

  public String getUnit() {
    return unit;
  }

  public void setUnit(String unit) {
    this.unit = unit;
  }
}

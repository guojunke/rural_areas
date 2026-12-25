package com.ruralareas.dto;

/**
 * 里程碑新增/修改表单（multipart 中除图片外的字段）。
 *
 * <p>title 可留空：新增时默认取上传图片的文件名（去掉扩展名）；修改时留空则保留原名称。
 */
public class MilestoneRequest {

  private Long id;
  private String title;
  private String remark;

  public MilestoneRequest() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getRemark() {
    return remark;
  }

  public void setRemark(String remark) {
    this.remark = remark;
  }
}

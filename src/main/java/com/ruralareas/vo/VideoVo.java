package com.ruralareas.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.List;

/**
 * /api/video/listVideoData 的行数据。
 *
 * <p>title 取代 pc 的拼写错误 tittle；fileNameList 由 service 补齐（businessType=video）。
 */
public class VideoVo {

  private Long id;

  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
  private LocalDateTime gmtCreate;

  private String title;

  /** 是否app端渲染：是 / 否（复用原 type 列）。 */
  private String type;

  private String remark;

  /** 附件文件名列表，SQL 不返回。 */
  private List<String> fileNameList;

  public VideoVo() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public LocalDateTime getGmtCreate() {
    return gmtCreate;
  }

  public void setGmtCreate(LocalDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public String getRemark() {
    return remark;
  }

  public void setRemark(String remark) {
    this.remark = remark;
  }

  public List<String> getFileNameList() {
    return fileNameList;
  }

  public void setFileNameList(List<String> fileNameList) {
    this.fileNameList = fileNameList;
  }
}

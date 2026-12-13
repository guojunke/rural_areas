package com.ruralareas.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.List;

/**
 * /api/notice/listNotice 的行数据：notice LEFT JOIN project / tender / project_type 的扁平结果。
 *
 * <p>fileNameList 不由 SQL 填充，由 service 用 FileAttachmentMapper 批量补齐
 * （businessType=notice、businessId=notice.id），前端按 /file/download?fileName= 渲染图片。
 */
public class NoticeVo {

  private Long id;

  /** 编号。 */
  private String num;

  private String projectName;

  private String tenderName;

  /** 通知单类型。 */
  private String type;

  /** 关联工程名称，来自 notice.pro_type_name。 */
  private String proTypeName;

  /** 描述。 */
  private String content;

  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
  private LocalDateTime gmtCreate;

  /** 附件文件名列表，SQL 不返回。 */
  private List<String> fileNameList;

  public NoticeVo() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getNum() {
    return num;
  }

  public void setNum(String num) {
    this.num = num;
  }

  public String getProjectName() {
    return projectName;
  }

  public void setProjectName(String projectName) {
    this.projectName = projectName;
  }

  public String getTenderName() {
    return tenderName;
  }

  public void setTenderName(String tenderName) {
    this.tenderName = tenderName;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public String getProTypeName() {
    return proTypeName;
  }

  public void setProTypeName(String proTypeName) {
    this.proTypeName = proTypeName;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public LocalDateTime getGmtCreate() {
    return gmtCreate;
  }

  public void setGmtCreate(LocalDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
  }

  public List<String> getFileNameList() {
    return fileNameList;
  }

  public void setFileNameList(List<String> fileNameList) {
    this.fileNameList = fileNameList;
  }
}

package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 日进度报告 daily_paper，pc 中只读，数据来自移动端。
 */
@TableName("daily_paper")
public class DailyPaper {

  @TableId(type = IdType.AUTO)
  private Long id;

  private Long projectId;

  private Long tenderId;

  private String content;

  /** 报告日期，列表按日期过滤时用它。 */
  private LocalDate paperDate;

  private LocalDateTime gmtCreate;

  private LocalDateTime gmtModified;

  @TableLogic
  @TableField("is_deleted")
  private Integer isDeleted;

  public DailyPaper() {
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

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public LocalDate getPaperDate() {
    return paperDate;
  }

  public void setPaperDate(LocalDate paperDate) {
    this.paperDate = paperDate;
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

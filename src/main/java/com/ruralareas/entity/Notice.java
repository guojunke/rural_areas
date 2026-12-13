package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 通知单 notice，pc 端只有列表与删除，创建来自移动端。
 */
@TableName("notice")
public class Notice {

  @TableId(type = IdType.AUTO)
  private Long id;

  /** 编号。 */
  private String num;

  private Long projectId;

  private Long tenderId;

  /** 关联工程量 id，列 pro_type_id。 */
  @TableField("pro_type_id")
  private Long proTypeId;

  /** 关联工程名称，列 pro_type_name。 */
  @TableField("pro_type_name")
  private String proTypeName;

  /** 通知单类型，取值见 notice_type_dict。 */
  private String type;

  /** 描述。 */
  private String content;

  private LocalDateTime gmtCreate;

  private LocalDateTime gmtModified;

  @TableLogic
  @TableField("is_deleted")
  private Integer isDeleted;

  public Notice() {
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

  public Long getProTypeId() {
    return proTypeId;
  }

  public void setProTypeId(Long proTypeId) {
    this.proTypeId = proTypeId;
  }

  public String getProTypeName() {
    return proTypeName;
  }

  public void setProTypeName(String proTypeName) {
    this.proTypeName = proTypeName;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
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

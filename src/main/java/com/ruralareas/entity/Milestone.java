package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 里程碑：后台维护的全局数据，不挂项目/标段，每个里程碑对应一张图片。
 *
 * <p>图片附件复用 file_attachment，businessType = milestone_image，businessId 为本表 id。
 */
@TableName("milestone")
public class Milestone {

  @TableId(type = IdType.AUTO)
  private Long id;

  /** 里程碑名称。 */
  private String title;

  /** 备注说明。 */
  private String remark;

  private LocalDateTime gmtCreate;

  private LocalDateTime gmtModified;

  @TableLogic
  @TableField("is_deleted")
  private Integer isDeleted;

  public Milestone() {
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

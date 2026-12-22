package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 资金拨付表：后台维护可上传的表格文件，app 端业主查看当前启用的表格。
 *
 * <p>附件复用 file_attachment（business_type=fund_payment，business_id=本表 id）。
 * 删除为物理删除（不设 is_deleted）：删除记录时同步清理附件记录与磁盘文件。
 * enabled 取 1 启用 / 0 停用；只要表内有记录，全表有且只有一条 enabled=1。
 */
@TableName("fund_payment")
public class FundPayment {

  @TableId(type = IdType.AUTO)
  private Long id;

  /** 文件名称（上传时的原始文件名）。 */
  private String fileName;

  /** 是否启用：1 启用 0 停用。 */
  private Integer enabled;

  private LocalDateTime gmtCreate;

  private LocalDateTime gmtModified;

  public FundPayment() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getFileName() {
    return fileName;
  }

  public void setFileName(String fileName) {
    this.fileName = fileName;
  }

  public Integer getEnabled() {
    return enabled;
  }

  public void setEnabled(Integer enabled) {
    this.enabled = enabled;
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
}

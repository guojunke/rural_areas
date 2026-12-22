package com.ruralareas.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/**
 * 资金拨付列表/启用数据行。enabled 对外返回布尔值，前端可直接用于开关展示。
 */
public class FundPaymentVo {

  private Long id;

  private String fileName;

  private Boolean enabled;

  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
  private LocalDateTime gmtCreate;

  public FundPaymentVo() {
  }

  public FundPaymentVo(Long id, String fileName, Boolean enabled, LocalDateTime gmtCreate) {
    this.id = id;
    this.fileName = fileName;
    this.enabled = enabled;
    this.gmtCreate = gmtCreate;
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

  public Boolean getEnabled() {
    return enabled;
  }

  public void setEnabled(Boolean enabled) {
    this.enabled = enabled;
  }

  public LocalDateTime getGmtCreate() {
    return gmtCreate;
  }

  public void setGmtCreate(LocalDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
  }
}

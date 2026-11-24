package com.ruralareas.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/**
 * /api/dailypaper/getDailyPaperList 的行数据：daily_paper LEFT JOIN project / tender。
 *
 * <p>日期过滤用 daily_paper.paper_date，但列表展示的时间列沿用 pc 的 gmtCreate（报告时间），
 * 与契约 2.6 一致，因此本 VO 不暴露 paperDate。
 */
public class DailyPaperVo {

  private Long id;

  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
  private LocalDateTime gmtCreate;

  private String projectName;

  private String tenderName;

  /** 报告内容。 */
  private String content;

  public DailyPaperVo() {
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

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }
}

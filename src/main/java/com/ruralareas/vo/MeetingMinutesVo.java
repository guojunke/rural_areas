package com.ruralareas.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.List;

/** 会议纪要列表/详情返回行。 */
public class MeetingMinutesVo {

  private Long id;

  private String title;

  @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "Asia/Shanghai")
  private LocalDateTime meetingTime;

  private String location;

  private String host;

  private String attendees;

  private String content;

  /** 图片文件名列表（businessType=meeting_minutes_image）。 */
  private List<String> imageList;

  /** 文件附件文件名列表（businessType=meeting_minutes_file）。 */
  private List<String> fileList;

  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
  private LocalDateTime gmtCreate;

  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
  private LocalDateTime gmtModified;

  public MeetingMinutesVo() {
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

  public LocalDateTime getMeetingTime() {
    return meetingTime;
  }

  public void setMeetingTime(LocalDateTime meetingTime) {
    this.meetingTime = meetingTime;
  }

  public String getLocation() {
    return location;
  }

  public void setLocation(String location) {
    this.location = location;
  }

  public String getHost() {
    return host;
  }

  public void setHost(String host) {
    this.host = host;
  }

  public String getAttendees() {
    return attendees;
  }

  public void setAttendees(String attendees) {
    this.attendees = attendees;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public List<String> getImageList() {
    return imageList;
  }

  public void setImageList(List<String> imageList) {
    this.imageList = imageList;
  }

  public List<String> getFileList() {
    return fileList;
  }

  public void setFileList(List<String> fileList) {
    this.fileList = fileList;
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

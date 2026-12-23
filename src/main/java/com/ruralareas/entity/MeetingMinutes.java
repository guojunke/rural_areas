package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 会议纪要：后台维护的全局数据，不挂项目/标段。
 *
 * <p>图片与文件附件复用 file_attachment，businessType 分别为
 * meeting_minutes_image / meeting_minutes_file，businessId 为本表 id。
 */
@TableName("meeting_minutes")
public class MeetingMinutes {

  @TableId(type = IdType.AUTO)
  private Long id;

  /** 会议主题。 */
  private String title;

  /** 会议时间。 */
  private LocalDateTime meetingTime;

  /** 会议地点。 */
  private String location;

  /** 主持人。 */
  private String host;

  /** 参会人员。 */
  private String attendees;

  /** 会议内容/纪要正文。 */
  private String content;

  private LocalDateTime gmtCreate;

  private LocalDateTime gmtModified;

  @TableLogic
  @TableField("is_deleted")
  private Integer isDeleted;

  public MeetingMinutes() {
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

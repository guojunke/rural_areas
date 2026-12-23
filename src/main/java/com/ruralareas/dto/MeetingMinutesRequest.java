package com.ruralareas.dto;

import java.util.List;

/**
 * 会议纪要新增/修改表单（multipart 中除图片/文件外的字段）。
 *
 * <p>keepImages / keepFiles 为修改时保留的已有附件文件名，未出现在列表中的旧附件会被清理。
 */
public class MeetingMinutesRequest {

  private Long id;
  private String title;
  private String meetingTime;
  private String location;
  private String host;
  private String attendees;
  private String content;
  private List<String> keepImages;
  private List<String> keepFiles;

  public MeetingMinutesRequest() {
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

  public String getMeetingTime() {
    return meetingTime;
  }

  public void setMeetingTime(String meetingTime) {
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

  public List<String> getKeepImages() {
    return keepImages;
  }

  public void setKeepImages(List<String> keepImages) {
    this.keepImages = keepImages;
  }

  public List<String> getKeepFiles() {
    return keepFiles;
  }

  public void setKeepFiles(List<String> keepFiles) {
    this.keepFiles = keepFiles;
  }
}

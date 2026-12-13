package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 通知单类型字典 notice_type_dict，供 /api/notice/getAllNoticeType 返回字符串数组。
 * 影音类型与标段资料类型仍是前端硬编码，不入表。
 */
@TableName("notice_type_dict")
public class NoticeTypeDict {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String name;

  private LocalDateTime gmtCreate;

  public NoticeTypeDict() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public LocalDateTime getGmtCreate() {
    return gmtCreate;
  }

  public void setGmtCreate(LocalDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
  }
}

package com.ruralareas.adminnotice.vo;

import java.util.List;

/**
 * 后台通知单管理只读视图。
 *
 * <p>数据来源为监理通知单表 supervisor_notice / supervisor_notice_entry，
 * 但本包是后台专用查询，不改动 app 端 supervisornotice 模块的任何逻辑。
 */
public final class AdminNoticeVos {

  private AdminNoticeVos() {
  }

  /** 列表行。 */
  public record ListVo(Long id, Integer serialNo, String title, String status, String statusName,
                       String content, String issuerName, Long tenderId, String tenderName,
                       String submitTime, Integer entryCount, List<String> fileNameList) {
  }

  /** 详情中的一轮。 */
  public record EntryVo(Integer round, String phase, String content, String userName, String submitTime,
                        String reviewerName, String reviewComment, String reviewedAt,
                        List<String> fileNameList) {
  }

  /** 详情。 */
  public record DetailVo(Long id, Integer serialNo, String title, String status, String statusName,
                         String issuerName, String tenderName, String submitTime, List<EntryVo> entries) {
  }
}

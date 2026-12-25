package com.ruralareas.controller;

import com.ruralareas.common.BizException;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.Notice;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.TenderData;
import com.ruralareas.mapper.NoticeMapper;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderDataMapper;
import com.ruralareas.nodeapproval.entity.NodeApproval;
import com.ruralareas.nodeapproval.mapper.NodeApprovalMapper;
import com.ruralareas.nodeapproval.support.NodeApprovalAttachment;
import com.ruralareas.support.FileStorage;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.supervisornotice.entity.SupervisorNotice;
import com.ruralareas.supervisornotice.entity.SupervisorNoticeEntry;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeEntryMapper;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeMapper;
import com.ruralareas.supervisornotice.support.NoticeAttachment;
import com.ruralareas.worklog.entity.WorkLog;
import com.ruralareas.worklog.entity.WorkLogEntry;
import com.ruralareas.worklog.mapper.WorkLogEntryMapper;
import com.ruralareas.worklog.mapper.WorkLogMapper;
import com.ruralareas.worklog.support.WorkLogAttachment;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FileController {

  private final FileStorage fileStorage;
  private final NoticeMapper noticeMapper;
  private final TenderDataMapper tenderDataMapper;
  private final ProjectTypeMapper projectTypeMapper;
  private final WorkLogEntryMapper workLogEntryMapper;
  private final WorkLogMapper workLogMapper;
  private final SupervisorNoticeEntryMapper noticeEntryMapper;
  private final SupervisorNoticeMapper supervisorNoticeMapper;
  private final NodeApprovalMapper nodeApprovalMapper;

  public FileController(FileStorage fileStorage, NoticeMapper noticeMapper,
      TenderDataMapper tenderDataMapper, ProjectTypeMapper projectTypeMapper,
      WorkLogEntryMapper workLogEntryMapper, WorkLogMapper workLogMapper,
      SupervisorNoticeEntryMapper noticeEntryMapper,
      SupervisorNoticeMapper supervisorNoticeMapper,
      NodeApprovalMapper nodeApprovalMapper) {
    this.fileStorage = fileStorage;
    this.noticeMapper = noticeMapper;
    this.tenderDataMapper = tenderDataMapper;
    this.projectTypeMapper = projectTypeMapper;
    this.workLogEntryMapper = workLogEntryMapper;
    this.workLogMapper = workLogMapper;
    this.noticeEntryMapper = noticeEntryMapper;
    this.supervisorNoticeMapper = supervisorNoticeMapper;
    this.nodeApprovalMapper = nodeApprovalMapper;
  }

  @GetMapping("/file/download")
  public ResponseEntity<Resource> download(@RequestParam String fileName) throws Exception {
    checkAttachmentScope(fileName);
    Resource resource = fileStorage.loadByFileName(fileName);
    String contentType;
    try {
      contentType = Files.probeContentType(resource.getFile().toPath());
    } catch (Exception ex) {
      contentType = null;
    }
    if (contentType == null) {
      contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
    String encoded = URLEncoder.encode(resource.getFilename(), StandardCharsets.UTF_8).replace("+", "%20");
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(contentType))
        .header("Content-Disposition", "inline; filename*=UTF-8''" + encoded)
        .body(resource);
  }

  /**
   * 附件同样属于业务数据：超管/业主放行；施工单位/监理只能下载本人标段附件。
   * video / policy_document 按设计为全局模块，维持全员可读。
   */
  private void checkAttachmentScope(String fileName) {
    if (ScopeFilter.canViewAll()) {
      return;
    }
    FileAttachment attachment = fileStorage.findAttachmentByFileName(fileName);
    if (attachment == null) {
      // 无字典记录的遗留文件无法判定归属，只读角色一律不放行。
      throw new BizException("文件不存在或无权访问");
    }
    String type = attachment.getBusinessType();
    Long businessId = attachment.getBusinessId();
    Long tenderId;
    if (FileAttachment.BIZ_NOTICE.equals(type)) {
      Notice notice = noticeMapper.selectById(businessId);
      tenderId = notice == null ? null : notice.getTenderId();
    } else if (FileAttachment.BIZ_TENDER_DATA.equals(type)) {
      TenderData data = tenderDataMapper.selectById(businessId);
      tenderId = data == null ? null : data.getTenderId();
    } else if (WorkLogAttachment.BIZ_TYPE.equals(type)) {
      // 日志附件挂在轮次 work_log_entry 上，标段取主表 work_log.tender_id。
      WorkLogEntry entry = workLogEntryMapper.selectById(businessId);
      WorkLog log = entry == null ? null : workLogMapper.selectById(entry.getLogId());
      tenderId = log == null ? null : log.getTenderId();
    } else if (NoticeAttachment.BIZ_TYPE.equals(type)) {
      // 通知单附件挂在轮次 supervisor_notice_entry 上，标段取主表 supervisor_notice.tender_id。
      SupervisorNoticeEntry entry = noticeEntryMapper.selectById(businessId);
      SupervisorNotice notice = entry == null ? null
          : supervisorNoticeMapper.selectById(entry.getNoticeId());
      tenderId = notice == null ? null : notice.getTenderId();
    } else if (NodeApprovalAttachment.BIZ_TYPE.equals(type)) {
      // 节点报验每轮一行 node_approval，businessId 即该行 id，标段直接取 tender_id。
      NodeApproval approval = nodeApprovalMapper.selectById(businessId);
      tenderId = approval == null ? null : approval.getTenderId();
    } else if (FileAttachment.BIZ_PROJECT_TYPE_ICON.equals(type)
        || FileAttachment.BIZ_PROJECT_TYPE_ENVIRONMENT.equals(type)
        || FileAttachment.BIZ_PROJECT_TYPE_DRAWING.equals(type)
        || FileAttachment.BIZ_PROJECT_TYPE_RECHECK.equals(type)) {
      ProjectType projectType = projectTypeMapper.selectById(businessId);
      tenderId = projectType == null ? null : projectType.getTenderId();
    } else if (FileAttachment.BIZ_FUND_PAYMENT.equals(type)) {
      // 资金拨付表格仅超管/业主可看，施工单位与监理无权访问（超管/业主已在上方放行）。
      throw new BizException("文件不存在或无权访问");
    } else if (FileAttachment.BIZ_VIDEO.equals(type)
        || FileAttachment.BIZ_POLICY_DOCUMENT.equals(type)
        || FileAttachment.BIZ_MEETING_MINUTES_IMAGE.equals(type)
        || FileAttachment.BIZ_MEETING_MINUTES_FILE.equals(type)
        || FileAttachment.BIZ_MILESTONE_IMAGE.equals(type)) {
      return;
    } else {
      throw new BizException("文件不存在或无权访问");
    }
    try {
      ScopeFilter.requireTenderAccess(tenderId);
    } catch (BizException ex) {
      throw new BizException("文件不存在或无权访问");
    }
  }
}

package com.ruralareas.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 上传附件 file_attachment，统一承载通知单/标段资料/现场影音/定位图标。
 *
 * <p>businessType 取值：notice | tender_data | video | policy_document | project_type_icon | project_type_environment | project_type_drawing | project_type_recheck。
 * 本表无 gmt_modified 与 is_deleted：附件不更新、不软删，删除随业务行清理。
 * fileName 是对外下载用的名字，storedPath 是相对 rural.upload.dir 的磁盘路径。
 */
@TableName("file_attachment")
public class FileAttachment {

  /** 业务类型：通知单。 */
  public static final String BIZ_NOTICE = "notice";

  /** 业务类型：标段资料。 */
  public static final String BIZ_TENDER_DATA = "tender_data";

  /** 业务类型：现场影音。 */
  public static final String BIZ_VIDEO = "video";

  /** 业务类型：规范政策文件。 */
  public static final String BIZ_POLICY_DOCUMENT = "policy_document";

  /** 业务类型：工程量定位图标。 */
  public static final String BIZ_PROJECT_TYPE_ICON = "project_type_icon";

  /** 业务类型：工程量环境图片。 */
  public static final String BIZ_PROJECT_TYPE_ENVIRONMENT = "project_type_environment";

  /** 业务类型：工程量图纸图片。 */
  public static final String BIZ_PROJECT_TYPE_DRAWING = "project_type_drawing";

  /** 业务类型：工程量复验报告（文件或图片）。 */
  public static final String BIZ_PROJECT_TYPE_RECHECK = "project_type_recheck";

  /** 业务类型：资金拨付表格。 */
  public static final String BIZ_FUND_PAYMENT = "fund_payment";

  /** 业务类型：会议纪要图片。 */
  public static final String BIZ_MEETING_MINUTES_IMAGE = "meeting_minutes_image";

  /** 业务类型：会议纪要文件附件。 */
  public static final String BIZ_MEETING_MINUTES_FILE = "meeting_minutes_file";

  /** 业务类型：里程碑图片。 */
  public static final String BIZ_MILESTONE_IMAGE = "milestone_image";

  @TableId(type = IdType.AUTO)
  private Long id;

  private String businessType;

  private Long businessId;

  private String fileName;

  private String storedPath;

  /** 文件字节数，列为 BIGINT，故用 Long 而非 BigDecimal。 */
  private Long fileSize;

  private String contentType;

  private LocalDateTime gmtCreate;

  public FileAttachment() {
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getBusinessType() {
    return businessType;
  }

  public void setBusinessType(String businessType) {
    this.businessType = businessType;
  }

  public Long getBusinessId() {
    return businessId;
  }

  public void setBusinessId(Long businessId) {
    this.businessId = businessId;
  }

  public String getFileName() {
    return fileName;
  }

  public void setFileName(String fileName) {
    this.fileName = fileName;
  }

  public String getStoredPath() {
    return storedPath;
  }

  public void setStoredPath(String storedPath) {
    this.storedPath = storedPath;
  }

  public Long getFileSize() {
    return fileSize;
  }

  public void setFileSize(Long fileSize) {
    this.fileSize = fileSize;
  }

  public String getContentType() {
    return contentType;
  }

  public void setContentType(String contentType) {
    this.contentType = contentType;
  }

  public LocalDateTime getGmtCreate() {
    return gmtCreate;
  }

  public void setGmtCreate(LocalDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
  }
}

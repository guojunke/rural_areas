-- ---------------------------------------------------------------------------
-- 会议纪要：后台维护的全局数据，不挂项目/标段
-- 图片与文件附件复用 file_attachment（business_type=meeting_minutes_image / meeting_minutes_file）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `meeting_minutes` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `title`        VARCHAR(255) NOT NULL COMMENT '会议主题',
  `meeting_time` DATETIME     DEFAULT NULL COMMENT '会议时间',
  `location`     VARCHAR(255) DEFAULT NULL COMMENT '会议地点',
  `host`         VARCHAR(128) DEFAULT NULL COMMENT '主持人',
  `attendees`    VARCHAR(512) DEFAULT NULL COMMENT '参会人员',
  `content`      LONGTEXT     DEFAULT NULL COMMENT '会议内容',
  `gmt_create`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted`   TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_meeting_time` (`meeting_time`),
  KEY `idx_meeting_title` (`title`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会议纪要';

-- ---------------------------------------------------------------------------
-- 里程碑：后台维护的全局数据，每个里程碑对应一张图片
-- 图片附件复用 file_attachment（business_type=milestone_image，business_id=本表 id）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `milestone` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `title`        VARCHAR(255) NOT NULL COMMENT '里程碑名称',
  `remark`       VARCHAR(500) DEFAULT NULL COMMENT '备注说明',
  `gmt_create`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted`   TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_milestone_title` (`title`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '里程碑';

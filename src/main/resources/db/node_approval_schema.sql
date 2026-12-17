-- 节点报验模块建表脚本
-- 仅新增 node_approval 一张表；附件复用 file_attachment。
-- 执行方式：mysql -h <host> -P <port> -u <user> -p < db/node_approval_schema.sql

USE `rural_areas`;

CREATE TABLE IF NOT EXISTS `node_approval` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `pro_type_id`    BIGINT       NOT NULL COMMENT '工程量 project_type.id',
  `node_key`       VARCHAR(64)  NOT NULL COMMENT '施工节点 key',
  `tender_id`      BIGINT       NOT NULL COMMENT '报验时所在标段 id',
  `tender_name`    VARCHAR(128) NOT NULL COMMENT '报验时标段名称快照',
  `round`          INT          NOT NULL COMMENT '本节点第几次报验，从 1 开始',
  `content`        TEXT         NOT NULL COMMENT '报验文字',
  `status`         VARCHAR(16)  NOT NULL COMMENT 'pending / approved / rejected',
  `reporter_id`    BIGINT       NOT NULL COMMENT '施工单位上报人',
  `reporter_name`  VARCHAR(64)  NOT NULL COMMENT '施工单位上报人姓名快照',
  `reviewer_id`    BIGINT       DEFAULT NULL COMMENT '监理审核人',
  `reviewer_name`  VARCHAR(64)  DEFAULT NULL COMMENT '监理审核人姓名快照',
  `review_comment` VARCHAR(512) DEFAULT NULL COMMENT '审核意见',
  `reviewed_at`    DATETIME     DEFAULT NULL,
  `submit_at`      DATETIME     NOT NULL COMMENT '本轮报验时间',
  `gmt_create`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted`     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_node_approval_round` (`pro_type_id`, `node_key`, `round`),
  KEY `idx_node_approval_pair` (`pro_type_id`, `node_key`),
  KEY `idx_node_approval_tender_status` (`tender_id`, `status`),
  KEY `idx_node_approval_submit` (`submit_at`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '工程量施工节点报验';

-- 附件复用 file_attachment：
-- business_type = node_approval_entry，business_id = node_approval.id

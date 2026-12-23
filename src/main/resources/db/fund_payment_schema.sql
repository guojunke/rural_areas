-- 资金拨付模块建表脚本（已有库升级用；新库直接执行 schema.sql 也会包含本表）
-- 执行方式：mysql -h <host> -P <port> -u <user> -p < db/fund_payment_schema.sql

USE `rural_areas`;

CREATE TABLE IF NOT EXISTS `fund_payment` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `file_name`    VARCHAR(255) NOT NULL COMMENT '文件名称（上传时的原始文件名）',
  `enabled`      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否启用：1 启用 0 停用',
  `gmt_create`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_fund_payment_enabled` (`enabled`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '资金拨付表';

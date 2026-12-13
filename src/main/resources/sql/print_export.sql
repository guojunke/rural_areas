-- ============================================================
-- 打印功能迭代：为日志/通知单增加级联筛选字段
-- 分支：feature/print-export
-- 适用：MySQL 8.x；在现有库上执行（幂等：重复执行会跳过已存在列）
-- ============================================================

-- 1) 监理通知单主表
ALTER TABLE `supervisor_notice`
  ADD COLUMN `tender_id`   BIGINT NULL COMMENT '标段ID（打印归档筛选）' AFTER `role_id`,
  ADD COLUMN `pro_type`    VARCHAR(32) NULL COMMENT '工程类型编码（打印归档筛选）' AFTER `tender_id`,
  ADD COLUMN `pro_type_id` BIGINT NULL COMMENT '工程量ID（打印归档筛选）' AFTER `pro_type`;

ALTER TABLE `supervisor_notice` ADD INDEX `idx_sn_tender` (`tender_id`);
ALTER TABLE `supervisor_notice` ADD INDEX `idx_sn_pro_type` (`pro_type`, `pro_type_id`);

-- 2) 施工/监理日志主表
ALTER TABLE `work_log`
  ADD COLUMN `tender_id`   BIGINT NULL COMMENT '标段ID（打印归档筛选）' AFTER `role_id`,
  ADD COLUMN `pro_type`    VARCHAR(32) NULL COMMENT '工程类型编码（打印归档筛选）' AFTER `tender_id`,
  ADD COLUMN `pro_type_id` BIGINT NULL COMMENT '工程量ID（打印归档筛选）' AFTER `pro_type`;

ALTER TABLE `work_log` ADD INDEX `idx_wl_tender` (`tender_id`);
ALTER TABLE `work_log` ADD INDEX `idx_wl_pro_type` (`pro_type`, `pro_type_id`);

-- 3) 历史数据回填（可选）：如移动端此前已传 tenderId 但未落库，可按业务需要手工回填。
-- UPDATE supervisor_notice n JOIN tender t ON ... SET n.tender_id = t.id WHERE n.tender_id IS NULL;
-- UPDATE work_log l JOIN tender t ON ... SET l.tender_id = t.id WHERE l.tender_id IS NULL;

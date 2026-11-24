-- 基础数据
-- 说明：pc 原有角色名由后端 /api/user/getRole 返回，原始取值不可得（前端只按下标渲染），
-- 这里按超管 + 两级业务角色重建，后续可在角色表内自行调整。
USE `rural_areas`;

INSERT INTO `sys_role` (`id`, `role_name`, `remark`)
VALUES (1, '超级管理员', '不绑定项目区，可见全部数据'),
       (2, '项目管理员', '绑定项目区，管理该项目区下标段与工程'),
       (3, '现场人员', '绑定标段，负责进度与资料填报')
ON DUPLICATE KEY UPDATE `role_name` = VALUES(`role_name`);

-- 通知单类型（pc 由 /notice/getAllNoticeType 返回字符串数组）
INSERT INTO `notice_type_dict` (`name`)
SELECT t.name FROM (
  SELECT '开工通知' AS name UNION ALL SELECT '整改通知' UNION ALL
  SELECT '停工通知' UNION ALL SELECT '复工通知' UNION ALL SELECT '验收通知'
) t
WHERE NOT EXISTS (SELECT 1 FROM `notice_type_dict` d WHERE d.name = t.name);

-- 基础数据
-- 说明：pc 原有角色名由后端 /api/user/getRole 返回，原始取值不可得（前端只按下标渲染），
-- 这里按超管 + 两级业务角色重建，后续可在角色表内自行调整。
USE `rural_areas`;

INSERT INTO `sys_role` (`id`, `role_name`, `remark`)
VALUES (1, '超级管理员', '可见全部数据，可修改，可管理用户'),
       (2, '业主', '可见全部数据，可修改，可管理用户'),
       (3, '施工单位', '仅可见并可修改本人绑定标段的数据'),
       (4, '监理', '仅可见本人绑定标段数据，只读不可修改')
ON DUPLICATE KEY UPDATE `role_name` = VALUES(`role_name`), `remark` = VALUES(`remark`);

-- 通知单类型（pc 由 /notice/getAllNoticeType 返回字符串数组）
INSERT INTO `notice_type_dict` (`name`)
SELECT t.name FROM (
  SELECT '开工通知' AS name UNION ALL SELECT '整改通知' UNION ALL
  SELECT '停工通知' UNION ALL SELECT '复工通知' UNION ALL SELECT '验收通知'
) t
WHERE NOT EXISTS (SELECT 1 FROM `notice_type_dict` d WHERE d.name = t.name);

# 监理通知单接口契约

> 独立模块：新表 `supervisor_notice` / `supervisor_notice_entry`，接口前缀 `/api/supervisorNotice`。
> 不改动日志模块与旧 `notice` 模块。建表脚本：`db/supervisor_notice_schema.sql`（需手工执行）。

## 角色与状态

| roleId | 角色 | 发起 | 回复 | 审核 | 可见 |
| --- | --- | --- | --- | --- | --- |
| 2 | 业主 | 否 | 否 | 否 | 仅已通过 |
| 3 | 施工单位 | 否 | 是 | 否 | 全部 |
| 4 | 监理 | 是 | 否 | 是 | 全部 |

其他角色不显示通知单菜单。

状态：`pending` 待回复 → `replied` 待审核 → `approved` 已通过 / `rejected` 已驳回；驳回后原回复人重新回复回到 `replied`，轮次 +1，历史保留。

## 接口

- `GET /api/supervisorNotice/permissions` → `{ canIssue, canReply, canReview, menuVisible, unreadCount }`
- `GET /api/supervisorNotice/list?status=&pageNum=&pageSize=` → `{ dataList, total }`
- `GET /api/supervisorNotice/reviewList?pageNum=&pageSize=` → 待审核回复分页
- `GET /api/supervisorNotice/detail?id=` → 详情（entries 按 round 升序，`round=1` 为监理发起）
- `POST /api/supervisorNotice/issue`：`multipart/form-data`：`title`、`content`、重复字段 `files`（≤9 张）→ `{ id }`
- `POST /api/supervisorNotice/reply`：`id`、`content`、`files`
- `POST /api/supervisorNotice/resubmit`：`id`、`content`、`files`
- `POST /api/supervisorNotice/review`：JSON `{ id, decision: 'approve' | 'reject', comment }`；驳回时 `comment` 必填

列表行：`{ id, serialNo, title, status, content, issuerName, submitTime, reviewedAt, reviewComment, entryCount, imageList }`，`content` / `imageList` 取首轮通知，审核信息取最新回复轮次。

详情轮次：`{ id, round, phase, content, status, submitTime, userName, reviewerName, reviewComment, reviewedAt, images }`。

附件复用 `file_attachment`：`business_type = supervisor_notice_entry`，`business_id` 为轮次 id；下载走 `/file/download?fileName=`。

未读数量：监理为待审核回复（`replied`）数量；施工单位为待回复（`pending`）数量；业主固定为 0。

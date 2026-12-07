# 施工日志 / 监理日志接口契约

本模块独立实现，见 `施工日志与监理日志-后端提示词.md`。建表脚本：`src/main/resources/db/worklog_schema.sql`（需手工执行）。

## 角色

| roleId | 角色 | 上报 | 列表可见 | 审核 |
| --- | --- | --- | --- | --- |
| 1 | 超级管理员 | 无 | 全部已通过 + 待其审核 | 两类 |
| 2 | 业主 | 无 | 全部已通过 + 待其审核 | 监理日志 |
| 3 | 施工单位 | 施工日志 | 仅自己上报的施工日志 | 无 |
| 4 | 监理 | 监理日志 | 自己上报的监理日志 + 全部施工日志 | 施工日志 |

状态：`pending` → `approved` / `rejected`；驳回后原上报人重新上报新增轮次并回到 `pending`，历史保留。

## 接口

前缀 `/api/worklog`，统一 `ApiResult` 信封。

| 方法 | 路径 | 参数 | data |
| --- | --- | --- | --- |
| GET | `/permissions` | 无 | `{canSubmit:[kind], canReview:[kind]}` |
| GET | `/list` | `kind?`, `status?`, `pageNum`, `pageSize` | `{dataList, total}` |
| GET | `/reviewList` | `kind?`, `pageNum`, `pageSize` | `{dataList, total}` |
| GET | `/detail` | `id` | 详情对象 |
| POST | `/submit` | multipart：`content` + `files` | `{id}` |
| POST | `/resubmit` | multipart：`id` + `content` + `files` | `null` |
| POST | `/review` | JSON：`{id, decision, comment}` | `null` |

列表行：`{id, kind, serialNo, status, content, reporterName, submitTime, reviewedAt, reviewComment, entryCount, imageList:[{fileName,url}]}`。`content` 与 `imageList` 取首轮；`submitTime` 精确到秒。
详情：`{id, kind, serialNo, status, reporterName, submitTime, entries:[{id, round, content, status, submitTime, reviewerName, reviewComment, reviewedAt, images:[{fileName,url}]}]}`，按 `round` 升序。
附件：`business_type=work_log_entry`，下载地址 `/file/download?fileName=`。

# 打印功能接口说明（feature/print-export）

## 背景

PC 后台新增「资料打印」页面，按「监理通知单 / 监理日志 / 施工日志」三个 tab 展示列表，
支持「标段 → 工程类型 → 工程量名称」三级级联筛选，并可一键生成 Word 文档与调用浏览器打印。

三个数据来源：

- 监理通知单：`supervisor_notice` + `supervisor_notice_entry`
- 监理日志：`work_log`（kind=supervision）+ `work_log_entry`
- 施工日志：`work_log`（kind=construction）+ `work_log_entry`

## 数据库变更

执行 `src/main/resources/sql/print_export.sql`，为 `supervisor_notice` 与 `work_log`
增加 `tender_id`、`pro_type`、`pro_type_id` 三列及索引；历史数据可用脚本中的注释示例回填。

移动端发起/上报接口（`/api/supervisorNotice/issue`、`/api/worklog/submit`）现可选接收
`tenderId`、`proType`、`proTypeId` 三个表单字段并落库，供打印筛选使用；不传时保持旧行为。

## 接口

所有接口沿用统一信封（`errorCode: "0"` 为成功），需登录 token。

### GET /api/print/list

统一列表，三个 tab 共用，按提交时间倒序。

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| category | string | `notice` / `supervision` / `construction`，空为全部 |
| tenderId | long | 标段 id，可选 |
| proType | string | 工程类型编码，可选 |
| proTypeId | long | 工程量 id，可选 |
| pageNum | int | 页码，默认 1 |
| pageSize | int | 每页条数，默认 20，上限 200 |

响应 `data`：`{ dataList: [PrintRecordVo], total }`。

`PrintRecordVo` 字段：
`key`(`notice:12`)、`category`、`categoryName`、`id`、`title`、`date`、`content`、
`person`、`status`、`tenderId`、`tenderName`、`proType`、`proTypeName`、`proTypeId`、
`proQuantityName`、`imageCount`、`images[{fileName,url}]`。

### GET /api/print/word

生成 Word 文档（二进制流，`application/vnd.openxmlformats-officedocument.wordprocessingml.document`）。

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| category | string | 传空字符串表示汇总三类（前端生成时固定传空） |
| tenderId / proType / proTypeId | 可选 | 同列表的级联筛选 |

排版规则：

- 三类资料合并后按提交时间**正序**排列；
- 每条资料输出：类别标题、时间、填报人、标段/工程类型/工程量、每轮内容与图片；
- 图片用 2 列 × 2 行表格排版，满 4 张插入分页符，**每页最多 4 张图片**；
- 图片字节来自 `FileStorage`，与 `/file/download` 同源。

前端使用 `docx-preview` 渲染 Blob 预览排版，可下载或直接调用 `window.print()` 连接打印机。

## 权限

- 超管（roleId=1）、业主（2）：可按标段等条件查看/打印全部可见状态数据；
- 施工（3）、监理（4）：强制限定在本人绑定标段，忽略前端传入的标段条件，防止越权。

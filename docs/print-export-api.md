# 打印功能接口说明（feature/print-export）

## 背景

PC 后台新增「资料打印」页面，按「监理通知单 / 监理日志 / 施工日志」三个 tab 展示列表，
并可一键生成 Word 文档与调用浏览器打印。**不做级联筛选，不给业务表新增字段。**

三个数据来源：

- 监理通知单：`supervisor_notice` + `supervisor_notice_entry`
- 监理日志：`work_log`（kind=supervision）+ `work_log_entry`
- 施工日志：`work_log`（kind=construction）+ `work_log_entry`

## 数据库变更

无。打印模块直接读取现有三张表，不新增列、不需要执行任何迁移脚本。

## 接口

所有接口沿用统一信封（`errorCode: "0"` 为成功），需登录 token。

### GET /api/print/list

统一列表，三个 tab 共用，按提交时间倒序。

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| category | string | `notice` / `supervision` / `construction`，空为全部 |
| pageNum | int | 页码，默认 1 |
| pageSize | int | 每页条数，默认 20，上限 200 |

响应 `data`：`{ dataList: [PrintRecordVo], total }`。

`PrintRecordVo` 字段：
`key`(`notice:12`)、`category`、`categoryName`、`id`、`title`、`date`、`content`、
`person`、`status`、`imageCount`、`images[{fileName,url}]`。

### GET /api/print/word

生成 Word 文档（二进制流，`application/vnd.openxmlformats-officedocument.wordprocessingml.document`）。

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| category | string | 传空字符串表示汇总三类（前端生成时固定传空） |

排版规则：

- 三类资料合并后按提交时间**正序**排列；
- 每条资料输出：类别标题、时间、填报人、每轮内容与图片；
- 图片用 2 列 × 2 行表格排版，满 4 张插入分页符，**每页最多 4 张图片**；
- 图片字节来自 `FileStorage`，与 `/file/download` 同源。

前端使用 `docx-preview` 渲染 Blob 预览排版，可下载或直接调用 `window.print()` 连接打印机。

## 权限

数据可见范围复用各模块现有列表规则：

- 通知单：按 `NoticeRoles.visibleStatuses(roleId)` 过滤可见状态；
- 日志：施工(3)仅本人施工日志、监理(4)可看全部施工日志+本人监理日志、
  业主(2)/超管(1)可看已通过+本角色可审核的待审核日志。

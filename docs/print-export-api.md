# 打印功能接口说明（feature/print-export）

## 背景

PC 后台新增「资料打印」页面，按「监理通知单 / 监理日志 / 施工日志」三个 tab 展示列表，
支持按提交时间筛选；操作列为**逐条**生成 Word / 打印，查询区另有**一键生成 Word** 按钮，
按当前 tab + 时间范围对列表全部数据一次性生成（不受分页限制），按时间正序排版。
**不做级联筛选，不给业务表新增字段。**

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
| startTime | string | 起始时间，`yyyy-MM-dd` 或 `yyyy-MM-dd HH:mm:ss`；仅日期含当天 00:00:00 |
| endTime | string | 结束时间，格式同上；仅日期含当天 23:59:59 |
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
| category | string | `notice` / `supervision` / `construction`，空为全部（一键生成时按当前 tab 传入） |
| startTime / endTime | string | 同列表接口，按提交时间筛选；一键生成时传入 |
| key | string | 单条记录标识 `category:id`，传入时只生成这一条（操作列生成/打印使用），优先级高于其他参数 |

排版规则（工程档案风格）：

- 匹配资料按提交时间**正序**排列；
- 页眉：文档名 + `RURAL PROJECT ARCHIVE`，底部细线；页脚：自动页码 `第 X 页 / 共 Y 页`；
- 封面标题区：主标题 + 暖金分隔线 + 筛选摘要 + 「资料类别 / 记录条数 / 图片数量」概览卡；
- 每条资料独立卡片：深蓝色类别签 + 标题（浅灰底）+ 提交时间/填报人/序号元信息 + 时间轴内容；
- 图片两列网格、浅灰描边、自动编号图注（图 1、图 2…），**整篇文档**累计满 4 张即分页；
- 主色深蓝 `#1F3B63`、点缀暖金 `#B08A3E`、正文宋体 / 标题微软雅黑；
- 图片字节来自 `FileStorage`，与 `/file/download` 同源。

前端使用 `docx-preview` 渲染 Blob 预览排版，可下载或直接调用 `window.print()` 连接打印机。

## 权限

数据可见范围：

- 超管(1) / 业主(2)：可查看全部状态、全部标段的数据（通知单与日志均不按状态过滤）；
- 通知单：其余角色按 `NoticeRoles.visibleStatuses(roleId)` 过滤可见状态；
- 日志：施工(3)仅本人施工日志、监理(4)可看全部施工日志+本人监理日志；
  施工(3)/监理(4)均限定在本人绑定标段。

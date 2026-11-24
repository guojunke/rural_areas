# rural_areas 接口契约

对照 pc 原系统（`goods_wisdom_pc`）实现，保持功能与响应结构等价。与 pc 的差异集中在三处，均已在本文件明确标注。

## 1. 全局约定

### 1.1 路径前缀
所有接口统一以 `/api` 开头。pc 只有用户模块带 `/api`（`/api/user/login`），其余模块裸路径（`/project/getProjectList`），本系统统一加前缀。

### 1.2 响应信封
沿用 pc 前端 axios 包装层的严格判断 `res.errorCode === '0'`，`errorCode` 必须是**字符串**：

```json
{ "errorCode": "0", "message": "", "success": true, "data": {} }
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| errorCode | string | `"0"` 成功；`"1"` 业务失败；`"401"` 未登录；`"500"` 服务端异常 |
| message | string | 失败原因，成功时为 `""`。pc 只读 `message`，不读 `errorMsg` |
| success | boolean | 与 errorCode 一致，pc 的 `/api/user/*` 与增删改分支判断此字段 |
| data | any | 业务载荷 |

分页载荷统一为：

```json
{ "dataList": [], "total": 0 }
```

### 1.3 鉴权
pc 前端预留了 `token` 请求头但从未签发（`sessionStorage.getItem('token')` 恒为空，且请求拦截器把 `withCredentials` 强制改为 `false`），实际等于无鉴权。**本系统补上真实 JWT**：

- `POST /api/user/login` 成功返回 `data.token`，前端存 `sessionStorage` 并在后续请求带 `token: <jwt>` 头（也接受 `Authorization: Bearer <jwt>`）。
- 票据过期或非法返回 `errorCode: "401"`，前端拦截器统一跳登录页。
- 免鉴权路径：`/api/user/login`、`/file/download`。

密码存储用 BCrypt，不再像 pc 那样把密码明文写进 `localStorage`。

### 1.4 字段命名修正
pc 中存在拼写错误与同义字段混用，本系统统一。前端与后端都按新名，**不保留旧名兼容**（当前无其他消费方）。

| pc 原名 | 本系统 | 出现位置 |
| --- | --- | --- |
| `proId` / `projectId` 混用 | 统一 `projectId` | 标段、通知单、资料的查询参数与请求体 |
| `tendersId` | `tenderId` | 同上 |
| `tiltle`（拼写错误） | `title` | 现场影音、标段资料 |
| `tanderProjectTypeList`（拼写错误） | `tenderList` | 项目区详情下挂标段 |
| `desc`（MySQL 保留字） | JSON 用 `description`，列名 `description` | 工程量 |
| `/api/user/getPages `（路径尾部空格） | `/api/user/getPages` | 用户列表 |
| `projectType/uploadPositionIcon`（缺前导斜杠） | `/api/projectType/uploadPositionIcon` | 定位图标上传 |

### 1.5 时间字段
统一 `gmtCreate` / `gmtModified`，格式 `yyyy-MM-dd HH:mm:ss`，时区 Asia/Shanghai。列表按日期过滤时入参名统一 `date`，格式 `yyyy-MM-dd`。

## 2. 模块与接口

### 2.1 用户 `UserManage`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| POST | `/api/user/login` | `{mobile, password}` | `{token, id, username, mobile, roleId, roleName, projectId, tenderId}` |
| POST | `/api/user/getPages` | `{keyword, pageNum, pageSize}` | 分页，行：`{id, username, mobile, roleId, roleName, projectId, projectName, tenderId, tenderName}` |
| POST | `/api/user/create` | `{username, mobile, password?, roleId, projectId, tenderId}` | `null` |
| POST | `/api/user/update` | `{id, username, mobile, roleId, projectId, tenderId}` | `null` |
| POST | `/api/user/resetPassword` | `{id, password}` | `null` |
| POST | `/api/user/delete` | `{id}` | `null` |
| POST | `/api/user/getRole` | 无 | `{"1":"超级管理员","2":"项目管理员","3":"现场人员"}` |

pc 用 `/api/user/update` 同时承担改资料和重置密码（靠有无 `password` 区分），本系统拆成 `resetPassword`。
pc 的删除是 `/api/user/delete/${id}` 路径参数，本系统改为请求体 `{id}`。
角色 1 为超级管理员，允许不绑定项目区；其余角色必须绑定项目区（沿用 pc 的校验）。

### 2.2 项目区 `project`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/project/getProjectList` | 无 | `[{id, projectName}]` |
| GET | `/api/project/getBackendProjectIndex` | `{projectId?, tenderId?}` | `[{id, projectName, standards, title, company, leader, phone, tenderList:[{id, tenderName, company, leader, phone, standards, title, projectTypeList:[{id, name, standards, description, quantity, contractPrice, type, typeName}]}]}]` |
| POST | `/api/project/add` | `{projectName}` | `null` |
| POST | `/api/project/update` | `{id, projectName}` | `null` |
| POST | `/api/project/delete` | `{id}` | `null` |

层级为 项目区 → 标段 → 工程量 三级，`getBackendProjectIndex` 一次返回整棵树供工程量管理页渲染。

### 2.3 标段 `tender`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/tender/getTendersList` | `{projectId?}` | `[{id, tenderName, projectId, company, leader, phone, standards, title, projectTypeList}]` |
| POST | `/api/tender/add` | `{tenderName, projectId, company, leader, phone}` | `null` |
| POST | `/api/tender/update` | `{id, tenderName, projectId, company, leader, phone}` | `null` |
| POST | `/api/tender/delete` | `{id}` | `null` |

### 2.4 工程量 `projectType`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/projectType/getAllProjectType` | 无 | `{"WELL":"井","ROAD":"路","BRIDGE":"桥","DAM":"坝","POOL":"塘","GREEN":"绿化","ELEC":"电","SMART":"智能","OTHER":"其他"}` |
| GET | `/api/projectType/getByTenderId` | `{tenderId}` | `[{id, type, typeName, name, standards, quantity, contractPrice, description}]` |
| POST | `/api/projectType/add` | `{type, name, standards, quantity, contractPrice, description, tenderId, projectId}` | `null` |
| POST | `/api/projectType/update` | 同上 + `{id}` | `null` |
| POST | `/api/projectType/delete` | `{id}` | `null` |
| GET | `/api/projectType/getPositionIconList` | `{projectId?, tenderId?, type?}` | `[{id, projectName, tendersVoList:[{tenderId, tenderName, projectTypePositionList:[{id, name, standards, type, roadIconList:[fileName]}]}]}]` |
| POST | `/api/projectType/uploadPositionIcon` | multipart：`files` + `{projectId, tenderId, proTypeId, typeName, type}` | `null` |

新增/编辑表单按工程类型显示不同字段（沿用 pc）：坝=名称+规格(米)；路=名称+规格(路宽,米)+数量(路长,米)；桥=名称+规格(桥宽)+数量(桥长)；井/塘/绿化/其他=仅名称。

pc 的 `/projectType/update` 把整行数据混进 FormData 一起提交，本系统只接收表单自身字段，多余的行数据不再回传。
上传接口的文件部件统一用**同名多部件 `files`**（不是 `files[]`，也不是 pc 的 `file0..fileN` / `file1..fileN`），后端对应 `@RequestParam("files") MultipartFile[] files`。

### 2.5 工程进度 `progress`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/progress/getTenderProgressList` | `{projectId, tenderId, type}` | `[{name, type, projectTypes:[{projectName, tenderName, name, standards, type, typeName, detailProcess:{id, proTypeId, items:[{key, label, dayNum, totalNum, unit}]}}]}]` |
| POST | `/api/progress/update` | `{proTypeId, items:[{key, dayNum, totalNum}]}` | `null` |
| GET | `/api/progress/getProcessItems` | `{type}` | `{processName, items:[{key, label, unit}]}` |

pc 把 9 类工程的进度项硬编码在前端，且提交时拼成 `{projectTypeEnum, wellProcess:{boreholeNew, boreholeOld, ...}}` 这种动态 key 结构。本系统把进度项字典移到服务端（`getProcessItems` + `ProcessItemDict`），提交体改为固定的 `items` 数组，前端按字典动态渲染。

进度项字典（与 pc 一致，`key` 即原 `newKey` 去掉 `New` 后缀）：

| type | 进度项 |
| --- | --- |
| WELL 井 | borehole 钻井、tubing 井管、wellbay 井台、pump 水泵、ditch 挖沟、dischargingTube 管道敷设、watergap 隐形出水口 |
| ROAD 路 | brace 清基、packing 垫层、roadbed 路面、end 收尾 |
| BRIDGE 桥 | excavation 基坑、packing 垫层、pier 桥墩、abutment 台帽、deck 桥面、end 收尾 |
| DAM 坝 | excavation 开挖、base 浇筑、dambody 坝体、revetment 护坡、stepLadder 步梯、desilt 清淤 |
| POOL 塘 | start 开挖、watergap 进出水口、stepLadder 步梯、fence 围栏、end 收尾 |
| GREEN 绿化 | ligustrumLucidum 大叶女贞、willow 柳树、end 收尾 |
| ELEC 电 | pole 线杆、ditch 挖沟、layCable 铺设电缆、transformer 变压器、end 收尾 |
| SMART 智能 | jb 井堡、device 设备、end 收尾 |
| OTHER 其他 | curr 进度 |

`dayNum` 为昨日新增进度，`totalNum` 为累计进度，对应 pc 的 `xNew` / `xOld`。保存时服务端将 `dayNum` 累加到已有累计值，并校验累计值不超过 100；请求中的 `totalNum` 仅用于展示兼容，不作为覆盖值。

### 2.6 日进度报告 `dailypaper`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/dailypaper/getDailyPaperList` | `{date, projectId, tenderId, pageNum, pageSize}` | 分页，行：`{id, gmtCreate, projectName, tenderName, content}` |

pc 该模块只读，本系统同样只读。

### 2.7 通知单 `notice`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/notice/getAllNoticeType` | 无 | `["开工通知", ...]`，前端自行前置"全部" |
| GET | `/api/notice/listNotice` | `{projectId, tenderId, type, pageNum, pageSize}` | 分页，行：`{id, num, projectName, tenderName, type, proTypeName, content, fileNameList:[fileName]}` |
| POST | `/api/notice/delete` | `{id}` | `null` |
| GET | `/file/download` | `?fileName=` | 二进制流，`Content-Type` 按文件类型 |

pc 的通知单只有查看和删除，数据由移动端写入。pc 的图片地址是硬编码的 `http://<server>/notice/downloadFile?fileName=`，本系统统一为 `/file/download`，前端通过 `VITE_API_BASE` 拼接，不再写死 IP。

### 2.8 现场影音 `video`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/video/listVideoData` | `{date, type, pageNum, pageSize}` | 分页，行：`{id, gmtCreate, title, type, remark, fileNameList}` |
| POST | `/api/video/add` | multipart：`files` + `{title, type, remark}` | `null` |
| POST | `/api/video/delete` | `{id}` | `null` |

类型固定两项：`施工技术及要求`、`现场视频及图片`（pc 前端硬编码，保持一致）。
pc 的文件字段名是 1 基的 `file1..fileN`，本系统统一为同名多部件 `files`。

### 2.9 标段资料 `tenderData`
| 方法 | 路径 | 请求 | data |
| --- | --- | --- | --- |
| GET | `/api/tenderData/listTenderData` | `{date, projectId, tenderId, type, pageNum, pageSize}` | 分页，行：`{id, gmtCreate, title, type, remark, projectName, tenderName, fileNameList}` |
| POST | `/api/tenderData/add` | multipart：`files` + `{title, projectId, tenderId, type, remark}` | `null` |
| POST | `/api/tenderData/delete` | `{id}` | `null` |

类型固定五项：`开工资料`、`过程资料`、`竣工资料`、`付款资料`、`验收资料`。

## 3. 数据模型

```
project 项目区
 └─ tender 标段 (project_id)
     └─ project_type 工程量 (tender_id, project_id, type)
         ├─ project_process 进度明细 (pro_type_id, item_key)
         └─ file_attachment 定位图标 (business_type=project_type_icon)
     ├─ notice 通知单 (project_id, tender_id, pro_type_id) ─ file_attachment
     ├─ tender_data 标段资料 (project_id, tender_id) ─ file_attachment
     └─ daily_paper 日报 (project_id, tender_id)
video 现场影音（全局，不挂项目）─ file_attachment
sys_user ─ project_id / tender_id，role_id=1 为超管
```

表结构见 `src/main/resources/db/schema.sql`。

## 4. 数据范围

非超管用户只能看到自己绑定项目区（及标段）下的数据。`getBackendProjectIndex`、`getTendersList`、各列表接口需按 `CurrentUser` 的 `projectId` / `tenderId` 过滤；`projectId=1` 的默认值行为（pc 工程进度页在项目区为空时默认取 1）不保留，改为必传。

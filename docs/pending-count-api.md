# 待处理数量查询接口

`GET /api/pendingCount`

该接口根据登录账号角色一次性返回四个菜单的待处理数量。可选参数：

- `tenderId`：按标段过滤。施工单位与监理强制限定为本人绑定的标段，未传时也按绑定标段统计，传入其他标段会被拒绝。
- `menuType`：只查询一个菜单。可选值：
  - `constructionLog`：施工日志
  - `supervisionLog`：监理日志
  - `supervisorNotice`：监理通知单
  - `nodeApproval`：节点审批

不传 `menuType` 时，返回四个菜单的数量；传入时只返回该菜单的数量。

```json
{
  "errorCode": "0",
  "message": "",
  "success": true,
  "data": {
    "counts": {
      "constructionLog": 3,
      "supervisionLog": 2,
      "supervisorNotice": 1,
      "nodeApproval": 4
    }
  }
}
```

数量规则：

- 施工日志：业主 0；监理统计施工单位上报的 `pending`；施工单位统计本人上报的 `rejected`。
- 监理日志：业主统计监理上报的 `pending`；监理统计本人上报的 `rejected`；施工单位 0。
- 监理通知单：业主 0；监理统计施工单位回复后的 `replied`；施工单位统计监理发起的 `pending`。
- 节点审批：业主 0；监理统计当前轮次 `pending`；施工单位统计本人上报的当前轮次 `rejected`。

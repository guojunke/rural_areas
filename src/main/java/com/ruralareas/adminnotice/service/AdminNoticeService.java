package com.ruralareas.adminnotice.service;

import com.ruralareas.adminnotice.vo.AdminNoticeVos.DetailVo;
import com.ruralareas.adminnotice.vo.AdminNoticeVos.ListVo;
import com.ruralareas.common.PageResult;

/** 后台通知单管理查询与删除。 */
public interface AdminNoticeService {

  PageResult<ListVo> page(String status, Long projectId, Long tenderId, long pageNum, long pageSize);

  DetailVo detail(Long id);

  /** 删除通知单（仅超管/业主可调用），同时清理其轮次记录。 */
  void delete(Long id);
}

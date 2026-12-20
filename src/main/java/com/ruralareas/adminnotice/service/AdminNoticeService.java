package com.ruralareas.adminnotice.service;

import com.ruralareas.adminnotice.vo.AdminNoticeVos.DetailVo;
import com.ruralareas.adminnotice.vo.AdminNoticeVos.ListVo;
import com.ruralareas.common.PageResult;

/** 后台通知单管理只读查询。 */
public interface AdminNoticeService {

  PageResult<ListVo> page(String status, Long projectId, Long tenderId, long pageNum, long pageSize);

  DetailVo detail(Long id);
}

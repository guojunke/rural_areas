package com.ruralareas.pendingcount.service;

import com.ruralareas.pendingcount.vo.PendingCountVo;

/**
 * 待处理数量查询。
 */
public interface PendingCountService {

    PendingCountVo query(Long tenderId, String menuType);
}

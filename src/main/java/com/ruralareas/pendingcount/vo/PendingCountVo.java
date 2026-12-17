package com.ruralareas.pendingcount.vo;

import java.util.Map;

/**
 * 菜单待处理数量。
 *
 * @param counts 菜单类型与数量；指定 menuType 时只返回该菜单
 */
public record PendingCountVo(Map<String, Long> counts) {
}

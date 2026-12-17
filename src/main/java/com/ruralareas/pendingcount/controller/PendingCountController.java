package com.ruralareas.pendingcount.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.pendingcount.service.PendingCountService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 四个待处理菜单的未读数量查询。
 */
@RestController
@RequestMapping("/api/pendingCount")
public class PendingCountController {

    private final PendingCountService pendingCountService;

    public PendingCountController(PendingCountService pendingCountService) {
        this.pendingCountService = pendingCountService;
    }

    @GetMapping
    public ApiResult<?> query(@RequestParam(required = false) Long tenderId,
                              @RequestParam(required = false) String menuType) {
        return ApiResult.ok(pendingCountService.query(tenderId, menuType));
    }
}

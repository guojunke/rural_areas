package com.ruralareas.adminnotice.controller;

import com.ruralareas.adminnotice.service.AdminNoticeService;
import com.ruralareas.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台通知单管理只读接口。
 *
 * <p>独立路由，不占用 app 端 /api/supervisorNotice 的任何接口，
 * 后台页面通过本接口读取监理通知单数据。
 */
@RestController
@RequestMapping("/api/adminNotice")
public class AdminNoticeController {

  private final AdminNoticeService adminNoticeService;

  public AdminNoticeController(AdminNoticeService adminNoticeService) {
    this.adminNoticeService = adminNoticeService;
  }

  @GetMapping("/list")
  public ApiResult<?> list(@RequestParam(required = false) String status,
      @RequestParam(required = false) Long projectId,
      @RequestParam(required = false) Long tenderId,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(adminNoticeService.page(status, projectId, tenderId,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }

  @GetMapping("/detail")
  public ApiResult<?> detail(@RequestParam Long id) {
    return ApiResult.ok(adminNoticeService.detail(id));
  }
}

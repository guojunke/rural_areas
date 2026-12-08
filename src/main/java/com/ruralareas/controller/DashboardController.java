package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.service.DashboardService;
import com.ruralareas.vo.DashboardVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

  private final DashboardService dashboardService;

  public DashboardController(DashboardService dashboardService) {
    this.dashboardService = dashboardService;
  }

  @GetMapping("/overview")
  public ApiResult<DashboardVo> overview() {
    return ApiResult.ok(dashboardService.overview());
  }
}

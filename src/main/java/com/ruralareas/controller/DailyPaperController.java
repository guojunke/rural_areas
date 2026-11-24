package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.service.DailyPaperService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dailypaper")
public class DailyPaperController {

  private final DailyPaperService dailyPaperService;

  public DailyPaperController(DailyPaperService dailyPaperService) {
    this.dailyPaperService = dailyPaperService;
  }

  @GetMapping("/getDailyPaperList")
  public ApiResult<?> list(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam(required = false) Long projectId,
      @RequestParam(required = false) Long tenderId,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(dailyPaperService.page(date, projectId, tenderId,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }
}

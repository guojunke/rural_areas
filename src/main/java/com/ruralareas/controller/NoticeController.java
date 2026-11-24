package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.service.NoticeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notice")
public class NoticeController {

  private final NoticeService noticeService;

  public NoticeController(NoticeService noticeService) {
    this.noticeService = noticeService;
  }

  @GetMapping("/getAllNoticeType")
  public ApiResult<?> types() {
    return ApiResult.ok(noticeService.types());
  }

  @GetMapping("/listNotice")
  public ApiResult<?> list(@RequestParam(required = false) Long projectId,
      @RequestParam(required = false) Long tenderId,
      @RequestParam(required = false) String type,
      @RequestParam(required = false) String proType,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(noticeService.page(projectId, tenderId, type, proType,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    noticeService.delete(request.id());
    return ApiResult.ok();
  }
}

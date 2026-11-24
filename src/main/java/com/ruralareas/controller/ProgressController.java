package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.ProgressUpdateRequest;
import com.ruralareas.service.ProgressService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

  private final ProgressService progressService;

  public ProgressController(ProgressService progressService) {
    this.progressService = progressService;
  }

  @GetMapping("/getTenderProgressList")
  public ApiResult<?> list(@RequestParam Long projectId, @RequestParam Long tenderId,
      @RequestParam(required = false) String type) {
    return ApiResult.ok(progressService.tenderProgress(projectId, tenderId, type));
  }

  @PostMapping("/update")
  public ApiResult<Void> update(@Valid @RequestBody ProgressUpdateRequest request) {
    progressService.update(request);
    return ApiResult.ok();
  }

  @GetMapping("/getProcessItems")
  public ApiResult<?> dictionary(@RequestParam String type) {
    return ApiResult.ok(progressService.dictionary(type));
  }
}

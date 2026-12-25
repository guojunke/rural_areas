package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.MilestoneRequest;
import com.ruralareas.service.MilestoneService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 后台里程碑管理：查询、新增、修改、删除，每个里程碑对应一张图片。
 *
 * <p>新增/修改通过 multipart 提交名称、备注与图片（image）；新增必须带图片，
 * 修改不传图片则保留原图。写接口仅超管/业主可调用。
 */
@RestController
@RequestMapping("/api/milestone")
public class MilestoneController {

  private final MilestoneService milestoneService;

  public MilestoneController(MilestoneService milestoneService) {
    this.milestoneService = milestoneService;
  }

  @GetMapping("/list")
  public ApiResult<?> list(@RequestParam(required = false) String keyword,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(milestoneService.page(keyword,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }

  @GetMapping("/detail")
  public ApiResult<?> detail(@RequestParam Long id) {
    return ApiResult.ok(milestoneService.detail(id));
  }

  @PostMapping("/add")
  public ApiResult<Void> add(@ModelAttribute MilestoneRequest request,
      @RequestParam(value = "image", required = false) MultipartFile image) {
    milestoneService.add(request, image);
    return ApiResult.ok();
  }

  @PostMapping("/update")
  public ApiResult<Void> update(@ModelAttribute MilestoneRequest request,
      @RequestParam(value = "image", required = false) MultipartFile image) {
    milestoneService.update(request, image);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    milestoneService.delete(request.id());
    return ApiResult.ok();
  }
}

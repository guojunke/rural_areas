package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.ApiDtos.ProjectTypeImageDeleteRequest;
import com.ruralareas.dto.ApiDtos.ProjectTypeRequest;
import com.ruralareas.dto.ApiDtos.ProjectTypeUpdateRequest;
import com.ruralareas.service.ProjectTypeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/projectType")
public class ProjectTypeController {

  private final ProjectTypeService projectTypeService;

  public ProjectTypeController(ProjectTypeService projectTypeService) {
    this.projectTypeService = projectTypeService;
  }

  @GetMapping("/getAllProjectType")
  public ApiResult<?> types() {
    return ApiResult.ok(projectTypeService.typeNames());
  }

  @GetMapping("/getByTenderId")
  public ApiResult<?> byTender(@RequestParam Long tenderId) {
    return ApiResult.ok(projectTypeService.byTender(tenderId));
  }

  @PostMapping("/add")
  public ApiResult<Long> add(@Valid @RequestBody ProjectTypeRequest request) {
    return ApiResult.ok(projectTypeService.add(request));
  }

  @PostMapping("/update")
  public ApiResult<Void> update(@Valid @RequestBody ProjectTypeUpdateRequest request) {
    projectTypeService.update(request);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    projectTypeService.delete(request.id());
    return ApiResult.ok();
  }

  @GetMapping("/getPositionIconList")
  public ApiResult<?> icons(@RequestParam(required = false) Long projectId,
      @RequestParam(required = false) Long tenderId, @RequestParam(required = false) String type) {
    return ApiResult.ok(projectTypeService.positionIcons(projectId, tenderId, type));
  }

  @PostMapping("/uploadPositionIcon")
  public ApiResult<Void> upload(@RequestParam("files") MultipartFile[] files,
      @RequestParam(required = false) Long projectId,
      @RequestParam(required = false) Long tenderId,
      @RequestParam Long proTypeId,
      @RequestParam(required = false) String typeName,
      @RequestParam(required = false) String type) {
    projectTypeService.uploadIcons(projectId, tenderId, proTypeId, files);
    return ApiResult.ok();
  }

  /** 工程量环境图片 / 图纸图片 / 复验报告，支持一次 multipart 上传多个文件。 */
  @PostMapping("/uploadImages")
  public ApiResult<Void> uploadImages(@RequestParam("files") MultipartFile[] files,
      @RequestParam Long proTypeId,
      @RequestParam String category) {
    projectTypeService.uploadImages(proTypeId, category, files);
    return ApiResult.ok();
  }

  @PostMapping("/deleteImage")
  public ApiResult<Void> deleteImage(@Valid @RequestBody ProjectTypeImageDeleteRequest request) {
    projectTypeService.deleteImage(request.proTypeId(), request.category(), request.fileName());
    return ApiResult.ok();
  }
}

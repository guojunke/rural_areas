package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.ApiDtos.TenderRequest;
import com.ruralareas.dto.ApiDtos.TenderUpdateRequest;
import com.ruralareas.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tender")
public class TenderController {

  private final ProjectService projectService;

  public TenderController(ProjectService projectService) {
    this.projectService = projectService;
  }

  @GetMapping("/getTendersList")
  public ApiResult<?> tenders(@RequestParam(required = false) Long projectId) {
    return ApiResult.ok(projectService.tenders(projectId));
  }

  @PostMapping("/add")
  public ApiResult<Void> add(@Valid @RequestBody TenderRequest request) {
    projectService.addTender(request);
    return ApiResult.ok();
  }

  @PostMapping("/update")
  public ApiResult<Void> update(@Valid @RequestBody TenderUpdateRequest request) {
    projectService.updateTender(request);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    projectService.deleteTender(request.id());
    return ApiResult.ok();
  }
}

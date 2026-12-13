package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.ApiDtos.ProjectRequest;
import com.ruralareas.dto.ApiDtos.ProjectUpdateRequest;
import com.ruralareas.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/project")
public class ProjectController {

  private final ProjectService projectService;

  public ProjectController(ProjectService projectService) {
    this.projectService = projectService;
  }

  @GetMapping("/getProjectList")
  public ApiResult<?> projects() {
    return ApiResult.ok(projectService.simpleList());
  }

  @GetMapping("/getBackendProjectIndex")
  public ApiResult<?> tree(@RequestParam(required = false) Long projectId,
      @RequestParam(required = false) Long tenderId) {
    return ApiResult.ok(projectService.tree(projectId, tenderId));
  }

  @PostMapping("/add")
  public ApiResult<Void> add(@Valid @RequestBody ProjectRequest request) {
    projectService.addProject(request);
    return ApiResult.ok();
  }

  @PostMapping("/update")
  public ApiResult<Void> update(@Valid @RequestBody ProjectUpdateRequest request) {
    projectService.updateProject(request);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    projectService.deleteProject(request.id());
    return ApiResult.ok();
  }
}

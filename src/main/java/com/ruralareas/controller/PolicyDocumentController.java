package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.ApiDtos.PolicyDocumentAddRequest;
import com.ruralareas.service.PolicyDocumentService;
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
@RequestMapping("/api/policyDocument")
public class PolicyDocumentController {

  private final PolicyDocumentService policyDocumentService;

  public PolicyDocumentController(PolicyDocumentService policyDocumentService) {
    this.policyDocumentService = policyDocumentService;
  }

  @GetMapping("/listPolicyDocumentData")
  public ApiResult<?> list(
      @RequestParam(required = false) String type,
      @RequestParam(required = false) String keyword,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(policyDocumentService.page(type, keyword,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }

  @PostMapping("/add")
  public ApiResult<Void> add(@Valid @ModelAttribute PolicyDocumentAddRequest request,
      @RequestParam("files") MultipartFile[] files) {
    policyDocumentService.add(request, files);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    policyDocumentService.delete(request.id());
    return ApiResult.ok();
  }
}

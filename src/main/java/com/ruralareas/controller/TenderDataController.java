package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.ApiDtos.TenderDataAddRequest;
import com.ruralareas.service.TenderDataService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/tenderData")
public class TenderDataController {

  private final TenderDataService tenderDataService;

  public TenderDataController(TenderDataService tenderDataService) {
    this.tenderDataService = tenderDataService;
  }

  @GetMapping("/listTenderData")
  public ApiResult<?> list(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam(required = false) Long projectId,
      @RequestParam(required = false) Long tenderId,
      @RequestParam(required = false) String type,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(tenderDataService.page(date, projectId, tenderId, type,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }

  @PostMapping("/add")
  public ApiResult<Void> add(@Valid @ModelAttribute TenderDataAddRequest request,
      @RequestParam("files") MultipartFile[] files) {
    tenderDataService.add(request, files);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    tenderDataService.delete(request.id());
    return ApiResult.ok();
  }
}

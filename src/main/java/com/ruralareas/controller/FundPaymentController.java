package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.common.BizException;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.service.FundPaymentService;
import com.ruralareas.support.FileStorage;
import jakarta.validation.Valid;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 资金拨付管理接口（后台维护 + app 端业主查看启用表格）。
 *
 * <p>写接口（上传、启用、删除）仅超管/业主可调用；查看与启用数据查询仅超管/业主可读。
 */
@RestController
@RequestMapping("/api/fundPayment")
public class FundPaymentController {

  private final FundPaymentService fundPaymentService;
  private final FileStorage fileStorage;

  public FundPaymentController(FundPaymentService fundPaymentService, FileStorage fileStorage) {
    this.fundPaymentService = fundPaymentService;
    this.fileStorage = fileStorage;
  }

  @GetMapping("/list")
  public ApiResult<?> list(@RequestParam(required = false) String keyword,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(fundPaymentService.page(keyword,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }

  /** 上传表格文件（支持一次上传多个，同名多部件 files）。 */
  @PostMapping("/add")
  public ApiResult<Void> add(@RequestParam("files") MultipartFile[] files) {
    fundPaymentService.add(files);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    fundPaymentService.delete(request.id());
    return ApiResult.ok();
  }

  @PostMapping("/enable")
  public ApiResult<Void> enable(@Valid @RequestBody IdRequest request) {
    fundPaymentService.enable(request.id());
    return ApiResult.ok();
  }

  /** app 端查询当前启用的资金拨付表格；没有启用数据时 data 为 null。 */
  @GetMapping("/enabled")
  public ApiResult<?> enabled() {
    return ApiResult.ok(fundPaymentService.enabled());
  }

  /** 读取某条资金拨付记录对应的表格文件，供后台/App 用 SheetJS 解析查看。 */
  @GetMapping("/file")
  public ResponseEntity<Resource> file(@RequestParam Long id) throws Exception {
    FileAttachment attachment = fundPaymentService.attachmentOf(id);
    Resource resource;
    try {
      resource = fileStorage.loadByStoredPath(attachment.getStoredPath());
    } catch (BizException ex) {
      throw new BizException("文件不存在");
    }
    String contentType;
    try {
      contentType = Files.probeContentType(resource.getFile().toPath());
    } catch (Exception ex) {
      contentType = null;
    }
    if (contentType == null) {
      contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
    String name = attachment.getFileName() == null ? resource.getFilename() : attachment.getFileName();
    String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(contentType))
        .header("Content-Disposition", "inline; filename*=UTF-8''" + encoded)
        .body(resource);
  }
}

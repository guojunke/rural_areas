package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.MeetingMinutesRequest;
import com.ruralareas.service.MeetingMinutesService;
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
 * 后台会议纪要管理：查询、新增、修改、删除。
 *
 * <p>新增/修改通过 multipart 同时提交纪要字段与图片（images）、文件（files）；
 * 修改时用 keepImages/keepFiles 指定保留的已有附件名。写接口仅超管/业主可调用。
 */
@RestController
@RequestMapping("/api/meetingMinutes")
public class MeetingMinutesController {

  private final MeetingMinutesService meetingMinutesService;

  public MeetingMinutesController(MeetingMinutesService meetingMinutesService) {
    this.meetingMinutesService = meetingMinutesService;
  }

  @GetMapping("/list")
  public ApiResult<?> list(@RequestParam(required = false) String keyword,
      @RequestParam(defaultValue = "1") int pageNum,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ApiResult.ok(meetingMinutesService.page(keyword,
        Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize))));
  }

  @GetMapping("/detail")
  public ApiResult<?> detail(@RequestParam Long id) {
    return ApiResult.ok(meetingMinutesService.detail(id));
  }

  @PostMapping("/add")
  public ApiResult<Void> add(@ModelAttribute MeetingMinutesRequest request,
      @RequestParam(value = "images", required = false) MultipartFile[] images,
      @RequestParam(value = "files", required = false) MultipartFile[] files) {
    meetingMinutesService.add(request, images, files);
    return ApiResult.ok();
  }

  @PostMapping("/update")
  public ApiResult<Void> update(@ModelAttribute MeetingMinutesRequest request,
      @RequestParam(value = "images", required = false) MultipartFile[] images,
      @RequestParam(value = "files", required = false) MultipartFile[] files) {
    meetingMinutesService.update(request, images, files);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    meetingMinutesService.delete(request.id());
    return ApiResult.ok();
  }
}

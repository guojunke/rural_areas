package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.dto.MeetingMinutesRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.MeetingMinutes;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.MeetingMinutesMapper;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.service.MeetingMinutesService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.vo.MeetingMinutesVo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MeetingMinutesServiceImpl implements MeetingMinutesService {

  private static final Set<String> IMAGE_EXTENSIONS = Set.of(
      "jpg", "jpeg", "png", "gif", "webp", "bmp");

  private static final List<DateTimeFormatter> TIME_FORMATS = List.of(
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

  private static final int MAX_CONTENT_LENGTH = 200_000;

  private final MeetingMinutesMapper meetingMinutesMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public MeetingMinutesServiceImpl(MeetingMinutesMapper meetingMinutesMapper,
      FileAttachmentMapper attachmentMapper, FileStorage fileStorage) {
    this.meetingMinutesMapper = meetingMinutesMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public PageResult<MeetingMinutesVo> page(String keyword, long pageNum, long pageSize) {
    QueryWrapper<MeetingMinutes> query = new QueryWrapper<>();
    if (keyword != null && !keyword.isBlank()) {
      String kw = keyword.trim();
      query.and(w -> w.like("title", kw).or().like("location", kw)
          .or().like("host", kw).or().like("attendees", kw).or().like("content", kw));
    }
    query.orderByDesc("gmt_create").orderByDesc("id");

    IPage<MeetingMinutes> result = meetingMinutesMapper.selectPage(new Page<>(pageNum, pageSize), query);
    List<MeetingMinutesVo> rows = result.getRecords().stream().map(this::toVo).toList();
    List<Long> ids = rows.stream().map(MeetingMinutesVo::getId).toList();
    Map<Long, List<String>> images = fileStorage.fileNamesByBusinessIds(
        FileAttachment.BIZ_MEETING_MINUTES_IMAGE, ids);
    Map<Long, List<String>> files = fileStorage.fileNamesByBusinessIds(
        FileAttachment.BIZ_MEETING_MINUTES_FILE, ids);
    rows.forEach(row -> {
      row.setImageList(images.getOrDefault(row.getId(), List.of()));
      row.setFileList(files.getOrDefault(row.getId(), List.of()));
    });
    return new PageResult<>(rows, result.getTotal());
  }

  @Override
  public MeetingMinutesVo detail(Long id) {
    MeetingMinutes row = require(id);
    MeetingMinutesVo vo = toVo(row);
    vo.setImageList(fileStorage.fileNamesOf(FileAttachment.BIZ_MEETING_MINUTES_IMAGE, id));
    vo.setFileList(fileStorage.fileNamesOf(FileAttachment.BIZ_MEETING_MINUTES_FILE, id));
    return vo;
  }

  @Override
  @Transactional
  public void add(MeetingMinutesRequest request, MultipartFile[] images, MultipartFile[] files) {
    requireWrite();
    MeetingMinutes row = new MeetingMinutes();
    applyRequest(row, request);
    List<MultipartFile> imageList = nonNull(images);
    List<MultipartFile> fileList = nonNull(files);
    validateUploads(imageList, fileList);

    meetingMinutesMapper.insert(row);
    List<FileAttachment> stored = new ArrayList<>();
    try {
      for (MultipartFile file : imageList) {
        stored.add(fileStorage.attach(file, FileAttachment.BIZ_MEETING_MINUTES_IMAGE, row.getId()));
      }
      for (MultipartFile file : fileList) {
        stored.add(fileStorage.attach(file, FileAttachment.BIZ_MEETING_MINUTES_FILE, row.getId()));
      }
    } catch (RuntimeException ex) {
      // 事务回滚数据库，同时清理已落盘文件，避免留下孤儿文件。
      for (FileAttachment attachment : stored) {
        fileStorage.deleteStored(attachment.getStoredPath());
      }
      throw ex;
    }
  }

  @Override
  @Transactional
  public void update(MeetingMinutesRequest request, MultipartFile[] images, MultipartFile[] files) {
    requireWrite();
    if (request == null || request.getId() == null) {
      throw new BizException("会议纪要不存在");
    }
    Long id = request.getId();
    require(id);
    MeetingMinutes parsed = new MeetingMinutes();
    applyRequest(parsed, request);
    List<MultipartFile> imageList = nonNull(images);
    List<MultipartFile> fileList = nonNull(files);
    validateUploads(imageList, fileList);

    Set<String> keepImages = cleanKeep(request.getKeepImages());
    Set<String> keepFiles = cleanKeep(request.getKeepFiles());
    List<FileAttachment> removeImages = removable(
        FileAttachment.BIZ_MEETING_MINUTES_IMAGE, id, keepImages);
    List<FileAttachment> removeFiles = removable(
        FileAttachment.BIZ_MEETING_MINUTES_FILE, id, keepFiles);

    meetingMinutesMapper.update(null, new UpdateWrapper<MeetingMinutes>()
        .eq("id", id)
        .set("title", parsed.getTitle())
        .set("meeting_time", parsed.getMeetingTime())
        .set("location", parsed.getLocation())
        .set("host", parsed.getHost())
        .set("attendees", parsed.getAttendees())
        .set("content", parsed.getContent())
        .set("gmt_modified", LocalDateTime.now()));

    for (FileAttachment attachment : removeImages) {
      attachmentMapper.deleteById(attachment.getId());
    }
    for (FileAttachment attachment : removeFiles) {
      attachmentMapper.deleteById(attachment.getId());
    }

    List<FileAttachment> stored = new ArrayList<>();
    try {
      for (MultipartFile file : imageList) {
        stored.add(fileStorage.attach(file, FileAttachment.BIZ_MEETING_MINUTES_IMAGE, id));
      }
      for (MultipartFile file : fileList) {
        stored.add(fileStorage.attach(file, FileAttachment.BIZ_MEETING_MINUTES_FILE, id));
      }
    } catch (RuntimeException ex) {
      for (FileAttachment attachment : stored) {
        fileStorage.deleteStored(attachment.getStoredPath());
      }
      throw ex;
    }

    // 新附件全部落库成功后再清理被移除的旧文件（此前失败可由事务回滚数据库记录）。
    for (FileAttachment attachment : removeImages) {
      fileStorage.deleteStored(attachment.getStoredPath());
    }
    for (FileAttachment attachment : removeFiles) {
      fileStorage.deleteStored(attachment.getStoredPath());
    }
  }

  @Override
  @Transactional
  public void delete(Long id) {
    requireWrite();
    require(id);
    List<FileAttachment> attachments = new ArrayList<>();
    attachments.addAll(attachmentsOf(FileAttachment.BIZ_MEETING_MINUTES_IMAGE, id));
    attachments.addAll(attachmentsOf(FileAttachment.BIZ_MEETING_MINUTES_FILE, id));
    for (FileAttachment attachment : attachments) {
      attachmentMapper.deleteById(attachment.getId());
    }
    meetingMinutesMapper.deleteById(id);
    for (FileAttachment attachment : attachments) {
      fileStorage.deleteStored(attachment.getStoredPath());
    }
  }

  private void applyRequest(MeetingMinutes row, MeetingMinutesRequest request) {
    if (request == null) {
      throw new BizException("会议纪要参数不能为空");
    }
    String title = request.getTitle() == null ? "" : request.getTitle().trim();
    if (title.isEmpty()) {
      throw new BizException("请输入会议主题");
    }
    if (title.length() > 255) {
      throw new BizException("会议主题过长（最多 255 字符）");
    }
    String location = trimToNull(request.getLocation());
    if (location != null && location.length() > 255) {
      throw new BizException("会议地点过长（最多 255 字符）");
    }
    String host = trimToNull(request.getHost());
    if (host != null && host.length() > 128) {
      throw new BizException("主持人过长（最多 128 字符）");
    }
    String attendees = trimToNull(request.getAttendees());
    if (attendees != null && attendees.length() > 512) {
      throw new BizException("参会人员过长（最多 512 字符）");
    }
    String content = trimToNull(request.getContent());
    if (content != null && content.length() > MAX_CONTENT_LENGTH) {
      throw new BizException("会议内容过长（最多 " + MAX_CONTENT_LENGTH + " 字符）");
    }
    row.setTitle(title);
    row.setMeetingTime(parseMeetingTime(request.getMeetingTime()));
    row.setLocation(location);
    row.setHost(host);
    row.setAttendees(attendees);
    row.setContent(content);
  }

  private LocalDateTime parseMeetingTime(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String value = raw.trim();
    for (DateTimeFormatter format : TIME_FORMATS) {
      try {
        return LocalDateTime.parse(value, format);
      } catch (DateTimeParseException ignored) {
        // try next format
      }
    }
    try {
      return LocalDate.parse(value).atStartOfDay();
    } catch (DateTimeParseException ignored) {
      // fall through
    }
    try {
      return LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    } catch (DateTimeParseException ignored) {
      // fall through
    }
    throw new BizException("会议时间格式不正确");
  }

  /** 预校验上传项，避免部分文件已经落盘后才因后续文件非法而失败。 */
  private void validateUploads(List<MultipartFile> images, List<MultipartFile> files) {
    for (MultipartFile file : images) {
      if (file == null || file.isEmpty()) {
        throw new BizException("上传图片为空");
      }
      validateFileName(file.getOriginalFilename());
      if (!isImage(file)) {
        throw new BizException("图片附件仅支持 jpg、jpeg、png、gif、webp、bmp 格式");
      }
    }
    for (MultipartFile file : files) {
      if (file == null || file.isEmpty()) {
        throw new BizException("上传文件为空");
      }
      validateFileName(file.getOriginalFilename());
    }
  }

  private void validateFileName(String originalName) {
    if (originalName == null || originalName.isBlank()) {
      throw new BizException("上传文件缺少有效文件名");
    }
    String name = originalName.replace('\\', '/');
    int slash = name.lastIndexOf('/');
    if (slash >= 0) {
      name = name.substring(slash + 1);
    }
    if (name.length() > 255) {
      throw new BizException("文件名过长（最多 255 字符）");
    }
    if (name.startsWith(".") || name.contains("..")) {
      throw new BizException("非法的文件名");
    }
  }

  private boolean isImage(MultipartFile file) {
    String contentType = file.getContentType();
    if (contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
      return true;
    }
    String name = file.getOriginalFilename();
    if (name == null) {
      return false;
    }
    String normalized = name.replace('\\', '/');
    int slash = normalized.lastIndexOf('/');
    if (slash >= 0) {
      normalized = normalized.substring(slash + 1);
    }
    int dot = normalized.lastIndexOf('.');
    if (dot < 0 || dot == normalized.length() - 1) {
      return false;
    }
    return IMAGE_EXTENSIONS.contains(normalized.substring(dot + 1).toLowerCase(Locale.ROOT));
  }

  private List<MultipartFile> nonNull(MultipartFile[] files) {
    List<MultipartFile> list = new ArrayList<>();
    if (files != null) {
      for (MultipartFile file : files) {
        if (file != null) {
          list.add(file);
        }
      }
    }
    return list;
  }

  private Set<String> cleanKeep(List<String> names) {
    Set<String> keep = new HashSet<>();
    if (names != null) {
      for (String name : names) {
        if (name != null && !name.isBlank()) {
          keep.add(name);
        }
      }
    }
    return keep;
  }

  private List<FileAttachment> attachmentsOf(String businessType, Long businessId) {
    return attachmentMapper.selectList(new QueryWrapper<FileAttachment>()
        .eq("business_type", businessType)
        .eq("business_id", businessId));
  }

  private List<FileAttachment> removable(String businessType, Long businessId, Set<String> keep) {
    List<FileAttachment> remove = new ArrayList<>();
    for (FileAttachment attachment : attachmentsOf(businessType, businessId)) {
      if (attachment.getFileName() == null || !keep.contains(attachment.getFileName())) {
        remove.add(attachment);
      }
    }
    return remove;
  }

  private MeetingMinutes require(Long id) {
    if (id == null) {
      throw new BizException("会议纪要不存在");
    }
    MeetingMinutes row = meetingMinutesMapper.selectById(id);
    if (row == null) {
      throw new BizException("会议纪要不存在");
    }
    return row;
  }

  private void requireWrite() {
    CurrentUser.Principal principal = CurrentUser.get();
    if (principal == null) {
      throw new BizException("登录状态已失效，请重新登录");
    }
    if (!principal.canWrite()) {
      throw new BizException("当前角色只有查看权限，无法操作会议纪要");
    }
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private MeetingMinutesVo toVo(MeetingMinutes row) {
    MeetingMinutesVo vo = new MeetingMinutesVo();
    vo.setId(row.getId());
    vo.setTitle(row.getTitle());
    vo.setMeetingTime(row.getMeetingTime());
    vo.setLocation(row.getLocation());
    vo.setHost(row.getHost());
    vo.setAttendees(row.getAttendees());
    vo.setContent(row.getContent());
    vo.setGmtCreate(row.getGmtCreate());
    vo.setGmtModified(row.getGmtModified());
    return vo;
  }
}

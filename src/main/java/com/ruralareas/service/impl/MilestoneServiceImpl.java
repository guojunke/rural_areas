package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.dto.MilestoneRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.Milestone;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.MilestoneMapper;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.service.MilestoneService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.vo.MilestoneVo;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MilestoneServiceImpl implements MilestoneService {

  private static final Set<String> IMAGE_EXTENSIONS = Set.of(
      "jpg", "jpeg", "png", "gif", "webp", "bmp");

  private final MilestoneMapper milestoneMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public MilestoneServiceImpl(MilestoneMapper milestoneMapper,
      FileAttachmentMapper attachmentMapper, FileStorage fileStorage) {
    this.milestoneMapper = milestoneMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public PageResult<MilestoneVo> page(String keyword, long pageNum, long pageSize) {
    QueryWrapper<Milestone> query = new QueryWrapper<>();
    if (keyword != null && !keyword.isBlank()) {
      String kw = keyword.trim();
      query.and(w -> w.like("title", kw).or().like("remark", kw));
    }
    query.orderByDesc("gmt_create").orderByDesc("id");

    IPage<Milestone> result = milestoneMapper.selectPage(new Page<>(pageNum, pageSize), query);
    List<MilestoneVo> rows = result.getRecords().stream().map(this::toVo).toList();
    List<Long> ids = rows.stream().map(MilestoneVo::getId).toList();
    Map<Long, List<String>> images = fileStorage.fileNamesByBusinessIds(
        FileAttachment.BIZ_MILESTONE_IMAGE, ids);
    rows.forEach(row -> {
      List<String> names = images.getOrDefault(row.getId(), List.of());
      row.setImageName(names.isEmpty() ? null : names.get(0));
    });
    return new PageResult<>(rows, result.getTotal());
  }

  @Override
  public MilestoneVo detail(Long id) {
    Milestone row = require(id);
    MilestoneVo vo = toVo(row);
    List<String> names = fileStorage.fileNamesOf(FileAttachment.BIZ_MILESTONE_IMAGE, id);
    vo.setImageName(names.isEmpty() ? null : names.get(0));
    return vo;
  }

  @Override
  @Transactional
  public void add(MilestoneRequest request, MultipartFile image) {
    requireWrite();
    if (image == null || image.isEmpty()) {
      throw new BizException("请上传里程碑图片");
    }
    validateImage(image);
    String remark = validateRemark(request == null ? null : request.getRemark());
    String title = resolveTitle(request == null ? null : request.getTitle(), image, null);

    Milestone row = new Milestone();
    row.setTitle(title);
    row.setRemark(remark);
    milestoneMapper.insert(row);

    List<FileAttachment> stored = new ArrayList<>();
    try {
      stored.add(fileStorage.attach(image, FileAttachment.BIZ_MILESTONE_IMAGE, row.getId()));
    } catch (RuntimeException ex) {
      for (FileAttachment attachment : stored) {
        fileStorage.deleteStored(attachment.getStoredPath());
      }
      throw ex;
    }
  }

  @Override
  @Transactional
  public void update(MilestoneRequest request, MultipartFile image) {
    requireWrite();
    if (request == null || request.getId() == null) {
      throw new BizException("里程碑不存在");
    }
    Long id = request.getId();
    Milestone existing = require(id);
    String remark = validateRemark(request.getRemark());
    String title = resolveTitle(request.getTitle(), image, existing.getTitle());
    boolean replaceImage = image != null && !image.isEmpty();
    if (replaceImage) {
      validateImage(image);
    }

    milestoneMapper.update(null, new UpdateWrapper<Milestone>()
        .eq("id", id)
        .set("title", title)
        .set("remark", remark)
        .set("gmt_modified", LocalDateTime.now()));

    if (replaceImage) {
      List<FileAttachment> oldImages = attachmentsOf(id);
      FileAttachment stored;
      try {
        stored = fileStorage.attach(image, FileAttachment.BIZ_MILESTONE_IMAGE, id);
      } catch (RuntimeException ex) {
        throw ex;
      }
      for (FileAttachment old : oldImages) {
        attachmentMapper.deleteById(old.getId());
      }
      for (FileAttachment old : oldImages) {
        fileStorage.deleteStored(old.getStoredPath());
      }
    }
  }

  @Override
  @Transactional
  public void delete(Long id) {
    requireWrite();
    require(id);
    List<FileAttachment> images = attachmentsOf(id);
    for (FileAttachment attachment : images) {
      attachmentMapper.deleteById(attachment.getId());
    }
    milestoneMapper.deleteById(id);
    for (FileAttachment attachment : images) {
      fileStorage.deleteStored(attachment.getStoredPath());
    }
  }

  private List<FileAttachment> attachmentsOf(Long milestoneId) {
    return attachmentMapper.selectList(new QueryWrapper<FileAttachment>()
        .eq("business_type", FileAttachment.BIZ_MILESTONE_IMAGE)
        .eq("business_id", milestoneId));
  }

  private String resolveTitle(String rawTitle, MultipartFile image, String fallbackTitle) {
    String title = trimToNull(rawTitle);
    if (title == null && image != null && !image.isEmpty()) {
      title = baseNameOf(image.getOriginalFilename());
    }
    if (title == null) {
      title = fallbackTitle;
    }
    if (title == null || title.isBlank()) {
      throw new BizException("请输入里程碑名称");
    }
    title = title.trim();
    if (title.length() > 255) {
      title = title.substring(0, 255);
    }
    return title;
  }

  private String baseNameOf(String originalName) {
    if (originalName == null || originalName.isBlank()) {
      return null;
    }
    String name = originalName.replace('\\', '/');
    int slash = name.lastIndexOf('/');
    if (slash >= 0) {
      name = name.substring(slash + 1);
    }
    int dot = name.lastIndexOf('.');
    if (dot > 0) {
      name = name.substring(0, dot);
    }
    String trimmed = name.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private String validateRemark(String raw) {
    String remark = trimToNull(raw);
    if (remark != null && remark.length() > 500) {
      throw new BizException("备注说明过长（最多 500 字符）");
    }
    return remark;
  }

  private void validateImage(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new BizException("请上传里程碑图片");
    }
    String originalName = file.getOriginalFilename();
    if (originalName == null || originalName.isBlank()) {
      throw new BizException("上传图片缺少有效文件名");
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
    if (!isImage(file)) {
      throw new BizException("里程碑图片仅支持 jpg、jpeg、png、gif、webp、bmp 格式");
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

  private Milestone require(Long id) {
    if (id == null) {
      throw new BizException("里程碑不存在");
    }
    Milestone row = milestoneMapper.selectById(id);
    if (row == null) {
      throw new BizException("里程碑不存在");
    }
    return row;
  }

  private void requireWrite() {
    CurrentUser.Principal principal = CurrentUser.get();
    if (principal == null) {
      throw new BizException("登录状态已失效，请重新登录");
    }
    if (!principal.canWrite()) {
      throw new BizException("当前角色只有查看权限，无法操作里程碑");
    }
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private MilestoneVo toVo(Milestone row) {
    MilestoneVo vo = new MilestoneVo();
    vo.setId(row.getId());
    vo.setTitle(row.getTitle());
    vo.setRemark(row.getRemark());
    vo.setGmtCreate(row.getGmtCreate());
    vo.setGmtModified(row.getGmtModified());
    return vo;
  }
}

package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.BizException;
import com.ruralareas.common.PageResult;
import com.ruralareas.dto.ApiDtos.VideoAddRequest;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.entity.Video;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.VideoMapper;
import com.ruralareas.service.VideoService;
import com.ruralareas.support.FileStorage;
import com.ruralareas.vo.VideoVo;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class VideoServiceImpl implements VideoService {

  /** 是否app端渲染，单选：是 / 否。 */
  private static final Set<String> TYPES = Set.of("是", "否");

  private final VideoMapper videoMapper;
  private final FileAttachmentMapper attachmentMapper;
  private final FileStorage fileStorage;

  public VideoServiceImpl(VideoMapper videoMapper, FileAttachmentMapper attachmentMapper,
      FileStorage fileStorage) {
    this.videoMapper = videoMapper;
    this.attachmentMapper = attachmentMapper;
    this.fileStorage = fileStorage;
  }

  @Override
  public PageResult<VideoVo> page(LocalDate date, String type, long pageNum, long pageSize) {
    IPage<VideoVo> page = videoMapper.selectVideoPage(new Page<>(pageNum, pageSize), type, date);
    Map<Long, List<String>> files = fileStorage.fileNamesByBusinessIds(
        FileAttachment.BIZ_VIDEO, page.getRecords().stream().map(VideoVo::getId).toList());
    page.getRecords().forEach(row -> row.setFileNameList(files.getOrDefault(row.getId(), List.of())));
    return new PageResult<>(page.getRecords(), page.getTotal());
  }

  @Override
  @Transactional
  public void add(VideoAddRequest request, MultipartFile[] files) {
    requireFiles(files);
    if (!TYPES.contains(request.type())) {
      throw new BizException("是否app端渲染取值不合法，只能是“是”或“否”");
    }
    Video video = new Video();
    video.setTitle(request.title());
    video.setType(request.type());
    video.setRemark(request.remark());
    videoMapper.insert(video);
    for (MultipartFile file : files) {
      fileStorage.attach(file, FileAttachment.BIZ_VIDEO, video.getId());
    }
  }

  @Override
  @Transactional
  public void delete(Long id) {
    Video video = videoMapper.selectById(id);
    if (video == null) {
      throw new BizException("影音记录不存在");
    }
    deleteAttachments(FileAttachment.BIZ_VIDEO, id);
    videoMapper.deleteById(id);
  }

  private void requireFiles(MultipartFile[] files) {
    if (files == null || files.length == 0) {
      throw new BizException("请选择要上传的文件");
    }
  }

  private void deleteAttachments(String businessType, Long id) {
    List<FileAttachment> attachments = attachmentMapper.selectList(new QueryWrapper<FileAttachment>()
        .eq("business_type", businessType).eq("business_id", id));
    attachmentMapper.delete(new QueryWrapper<FileAttachment>()
        .eq("business_type", businessType).eq("business_id", id));
    attachments.forEach(attachment -> fileStorage.deleteStored(attachment.getStoredPath()));
  }
}

package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.dto.ApiDtos.VideoAddRequest;
import com.ruralareas.vo.VideoVo;
import java.time.LocalDate;
import org.springframework.web.multipart.MultipartFile;

public interface VideoService {

  PageResult<VideoVo> page(LocalDate date, String type, long pageNum, long pageSize);

  void add(VideoAddRequest request, MultipartFile[] files);

  void delete(Long id);
}

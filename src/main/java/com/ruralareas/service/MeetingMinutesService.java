package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.dto.MeetingMinutesRequest;
import com.ruralareas.vo.MeetingMinutesVo;
import org.springframework.web.multipart.MultipartFile;

public interface MeetingMinutesService {

  PageResult<MeetingMinutesVo> page(String keyword, long pageNum, long pageSize);

  MeetingMinutesVo detail(Long id);

  void add(MeetingMinutesRequest request, MultipartFile[] images, MultipartFile[] files);

  void update(MeetingMinutesRequest request, MultipartFile[] images, MultipartFile[] files);

  void delete(Long id);
}

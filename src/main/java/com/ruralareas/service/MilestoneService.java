package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.dto.MilestoneRequest;
import com.ruralareas.vo.MilestoneVo;
import org.springframework.web.multipart.MultipartFile;

public interface MilestoneService {

  PageResult<MilestoneVo> page(String keyword, long pageNum, long pageSize);

  MilestoneVo detail(Long id);

  void add(MilestoneRequest request, MultipartFile image);

  void update(MilestoneRequest request, MultipartFile image);

  void delete(Long id);
}

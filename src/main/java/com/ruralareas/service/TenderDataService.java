package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.dto.ApiDtos.TenderDataAddRequest;
import com.ruralareas.vo.TenderDataVo;
import java.time.LocalDate;
import org.springframework.web.multipart.MultipartFile;

public interface TenderDataService {

  PageResult<TenderDataVo> page(LocalDate date, Long projectId, Long tenderId, String type,
      long pageNum, long pageSize);

  void add(TenderDataAddRequest request, MultipartFile[] files);

  void delete(Long id);
}

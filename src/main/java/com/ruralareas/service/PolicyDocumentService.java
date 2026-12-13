package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.dto.ApiDtos.PolicyDocumentAddRequest;
import com.ruralareas.vo.PolicyDocumentVo;
import org.springframework.web.multipart.MultipartFile;

public interface PolicyDocumentService {

  PageResult<PolicyDocumentVo> page(String type, String keyword, long pageNum, long pageSize);

  void add(PolicyDocumentAddRequest request, MultipartFile[] files);

  void delete(Long id);
}

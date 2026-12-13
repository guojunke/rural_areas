package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.vo.NoticeVo;
import java.util.List;

public interface NoticeService {

  List<String> types();

  PageResult<NoticeVo> page(Long projectId, Long tenderId, String type, String proType,
      long pageNum, long pageSize);

  void delete(Long id);
}

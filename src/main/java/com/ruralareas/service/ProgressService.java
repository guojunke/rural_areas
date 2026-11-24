package com.ruralareas.service;

import com.ruralareas.dto.ApiDtos.ProgressUpdateRequest;
import com.ruralareas.support.ProcessItemDict;
import com.ruralareas.vo.ProcessValueItemVo;
import com.ruralareas.vo.ProgressGroupVo;
import java.util.List;
import java.util.Map;

public interface ProgressService {

  Map<String, Object> dictionary(String type);

  List<ProgressGroupVo> tenderProgress(Long projectId, Long tenderId, String type);

  void update(ProgressUpdateRequest request);

  List<ProcessValueItemVo> dictionaryItems(String type);
}

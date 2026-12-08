package com.ruralareas.service;

import com.ruralareas.dto.ApiDtos.ProjectTypeRequest;
import com.ruralareas.dto.ApiDtos.ProjectTypeUpdateRequest;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.vo.PositionIconProjectVo;
import com.ruralareas.vo.ProjectTypeVo;
import java.util.List;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface ProjectTypeService {

  Map<String, String> typeNames();

  List<ProjectTypeVo> byTender(Long tenderId);

  Long add(ProjectTypeRequest request);

  void update(ProjectTypeUpdateRequest request);

  void delete(Long id);

  List<PositionIconProjectVo> positionIcons(Long projectId, Long tenderId, String type);

  void uploadIcons(Long projectId, Long tenderId, Long proTypeId, MultipartFile[] files);

  void uploadImages(Long proTypeId, String category, MultipartFile[] files);

  void deleteImage(Long proTypeId, String category, String fileName);

  ProjectType require(Long id);
}

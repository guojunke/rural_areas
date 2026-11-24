package com.ruralareas.service;

import com.ruralareas.dto.ApiDtos.ProjectRequest;
import com.ruralareas.dto.ApiDtos.ProjectUpdateRequest;
import com.ruralareas.dto.ApiDtos.TenderRequest;
import com.ruralareas.dto.ApiDtos.TenderUpdateRequest;
import com.ruralareas.vo.ProjectTreeVo;
import com.ruralareas.vo.TenderVo;
import java.util.List;

public interface ProjectService {

  List<ProjectTreeVo> tree(Long requestedProjectId, Long requestedTenderId);

  List<ProjectTreeVo> simpleList();

  void addProject(ProjectRequest request);

  void updateProject(ProjectUpdateRequest request);

  void deleteProject(Long id);

  List<TenderVo> tenders(Long requestedProjectId);

  void addTender(TenderRequest request);

  void updateTender(TenderUpdateRequest request);

  void deleteTender(Long id);
}

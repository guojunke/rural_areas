package com.ruralareas.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruralareas.common.PageResult;
import com.ruralareas.mapper.DailyPaperMapper;
import com.ruralareas.service.DailyPaperService;
import com.ruralareas.support.ScopeFilter;
import com.ruralareas.vo.DailyPaperVo;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class DailyPaperServiceImpl implements DailyPaperService {

  private final DailyPaperMapper dailyPaperMapper;

  public DailyPaperServiceImpl(DailyPaperMapper dailyPaperMapper) {
    this.dailyPaperMapper = dailyPaperMapper;
  }

  @Override
  public PageResult<DailyPaperVo> page(LocalDate date, Long projectId, Long tenderId,
      long pageNum, long pageSize) {
    ScopeFilter.Scope scope = ScopeFilter.resolve(projectId, tenderId);
    IPage<DailyPaperVo> page = dailyPaperMapper.selectDailyPaperPage(
        new Page<>(pageNum, pageSize), scope.projectId(), scope.tenderId(), date);
    return new PageResult<>(page.getRecords(), page.getTotal());
  }
}

package com.ruralareas.service;

import com.ruralareas.common.PageResult;
import com.ruralareas.vo.DailyPaperVo;
import java.time.LocalDate;

public interface DailyPaperService {

  PageResult<DailyPaperVo> page(LocalDate date, Long projectId, Long tenderId, long pageNum, long pageSize);
}

package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.Tender;
import org.apache.ibatis.annotations.Mapper;

/**
 * 标段访问层。/api/tender/getTendersList 用 QueryWrapper 按 projectId 取列表，
 * 工程量由 service 另查 project_type 后挂到 TenderVo.projectTypeList。
 */
@Mapper
public interface TenderMapper extends BaseMapper<Tender> {
}

package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.Project;
import org.apache.ibatis.annotations.Mapper;

/**
 * 项目区访问层。树接口用 BaseMapper 的 QueryWrapper 取全量后在 service 内分组，
 * 数据范围（契约 4）由 ScopeFilter 给出 projectId 后作为 wrapper 条件。
 */
@Mapper
public interface ProjectMapper extends BaseMapper<Project> {
}

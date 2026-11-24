package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruralareas.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色表访问层。/api/user/getRole 直接 selectList 后拼成 id -&gt; roleName 的映射。
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
}

package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruralareas.entity.SysUser;
import com.ruralareas.vo.SysUserVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户表访问层。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

  /**
   * /api/user/getPages 的用户分页，带出 roleName / projectName / tenderName。
   *
   * <p>分页由 PaginationInnerInterceptor 依据 page 参数自动改写，返回类型必须是 IPage。
   * 这是手写的 JOIN 查询，逻辑删除条件（is_deleted = 0）已在 SQL 内手工补齐。
   * projectId / tenderId 供契约 4 的数据范围过滤使用，超管传 null 即不过滤。
   */
  @Select("""
      <script>
      SELECT u.id, u.username, u.mobile, u.role_id, r.role_name,
             u.project_id, p.project_name, u.tender_id, t.tender_name
      FROM sys_user u
      LEFT JOIN sys_role r ON r.id = u.role_id
      LEFT JOIN project p ON p.id = u.project_id AND p.is_deleted = 0
      LEFT JOIN tender t ON t.id = u.tender_id AND t.is_deleted = 0
      WHERE u.is_deleted = 0
      <if test="keyword != null and keyword != ''">
        AND (u.username LIKE CONCAT('%', #{keyword}, '%') OR u.mobile LIKE CONCAT('%', #{keyword}, '%'))
      </if>
      <if test="projectId != null">
        AND u.project_id = #{projectId}
      </if>
      <if test="tenderId != null">
        AND u.tender_id = #{tenderId}
      </if>
      ORDER BY u.id DESC
      </script>
      """)
  IPage<SysUserVo> selectUserPage(IPage<SysUserVo> page,
      @Param("keyword") String keyword,
      @Param("projectId") Long projectId,
      @Param("tenderId") Long tenderId);
}

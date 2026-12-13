package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruralareas.entity.Notice;
import com.ruralareas.vo.NoticeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 通知单访问层。
 */
@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {

  /**
   * /api/notice/listNotice 的分页（契约 2.7）。
   *
   * <p>type 过滤的是 notice.type（通知单类型，取值来自 notice_type_dict）；
   * 关联的工程类型枚举码需要过滤时走 proType（project_type.type），一般传 null。
   * fileNameList 不在本 SQL 内，由 service 用 FileAttachmentMapper 批量补齐。
   * 手写 JOIN，逻辑删除条件已手工补齐；分页由 PaginationInnerInterceptor 依据 page 参数处理。
   */
  @Select("""
      <script>
      SELECT n.id, n.num, p.project_name, t.tender_name, n.type,
             n.pro_type_name, n.content, n.gmt_create
      FROM notice n
      LEFT JOIN project p ON p.id = n.project_id AND p.is_deleted = 0
      LEFT JOIN tender t ON t.id = n.tender_id AND t.is_deleted = 0
      LEFT JOIN project_type pt ON pt.id = n.pro_type_id AND pt.is_deleted = 0
      WHERE n.is_deleted = 0
      <if test="projectId != null">
        AND n.project_id = #{projectId}
      </if>
      <if test="tenderId != null">
        AND n.tender_id = #{tenderId}
      </if>
      <if test="type != null and type != ''">
        AND n.type = #{type}
      </if>
      <if test="proType != null and proType != ''">
        AND pt.type = #{proType}
      </if>
      ORDER BY n.id DESC
      </script>
      """)
  IPage<NoticeVo> selectNoticePage(IPage<NoticeVo> page,
      @Param("projectId") Long projectId,
      @Param("tenderId") Long tenderId,
      @Param("type") String type,
      @Param("proType") String proType);
}

package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruralareas.entity.TenderData;
import com.ruralareas.vo.TenderDataVo;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 标段资料访问层。
 */
@Mapper
public interface TenderDataMapper extends BaseMapper<TenderData> {

  /**
   * /api/tenderData/listTenderData 的分页（契约 2.9）。
   *
   * <p>date 按 gmt_create 的日期部分比较（tender_data 没有独立的业务日期列）；
   * type 是资料类型（开工/过程/竣工/付款/验收）；fileNameList 由 service 补齐。
   * 手写 JOIN，逻辑删除条件已手工补齐；分页由 PaginationInnerInterceptor 处理。
   */
  @Select("""
      <script>
      SELECT td.id, td.title, td.type, td.remark, td.gmt_create,
             p.project_name, t.tender_name
      FROM tender_data td
      LEFT JOIN project p ON p.id = td.project_id AND p.is_deleted = 0
      LEFT JOIN tender t ON t.id = td.tender_id AND t.is_deleted = 0
      WHERE td.is_deleted = 0
      <if test="projectId != null">
        AND td.project_id = #{projectId}
      </if>
      <if test="tenderId != null">
        AND td.tender_id = #{tenderId}
      </if>
      <if test="type != null and type != ''">
        AND td.type = #{type}
      </if>
      <if test="date != null">
        AND DATE(td.gmt_create) = #{date}
      </if>
      ORDER BY td.id DESC
      </script>
      """)
  IPage<TenderDataVo> selectTenderDataPage(IPage<TenderDataVo> page,
      @Param("projectId") Long projectId,
      @Param("tenderId") Long tenderId,
      @Param("type") String type,
      @Param("date") LocalDate date);
}

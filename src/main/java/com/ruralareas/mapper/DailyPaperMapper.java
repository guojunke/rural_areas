package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruralareas.entity.DailyPaper;
import com.ruralareas.vo.DailyPaperVo;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 日进度报告访问层，本模块只读（数据由移动端写入）。
 */
@Mapper
public interface DailyPaperMapper extends BaseMapper<DailyPaper> {

  /**
   * /api/dailypaper/getDailyPaperList 的分页（契约 2.6）。
   *
   * <p>date 过滤的是业务日期 paper_date（不是 gmt_create），与其他模块按创建时间过滤不同；
   * 列表展示的时间列仍是 gmtCreate，与 pc 的「报告时间」一致。
   */
  @Select("""
      <script>
      SELECT dp.id, dp.gmt_create, p.project_name, t.tender_name, dp.content
      FROM daily_paper dp
      LEFT JOIN project p ON p.id = dp.project_id AND p.is_deleted = 0
      LEFT JOIN tender t ON t.id = dp.tender_id AND t.is_deleted = 0
      WHERE dp.is_deleted = 0
      <if test="projectId != null">
        AND dp.project_id = #{projectId}
      </if>
      <if test="tenderId != null">
        AND dp.tender_id = #{tenderId}
      </if>
      <if test="date != null">
        AND dp.paper_date = #{date}
      </if>
      ORDER BY dp.paper_date DESC, dp.id DESC
      </script>
      """)
  IPage<DailyPaperVo> selectDailyPaperPage(IPage<DailyPaperVo> page,
      @Param("projectId") Long projectId,
      @Param("tenderId") Long tenderId,
      @Param("date") LocalDate date);
}

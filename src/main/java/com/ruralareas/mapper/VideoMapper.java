package com.ruralareas.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruralareas.entity.Video;
import com.ruralareas.vo.VideoVo;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 现场影音访问层。
 */
@Mapper
public interface VideoMapper extends BaseMapper<Video> {

  /**
   * /api/video/listVideoData 的分页（契约 2.8）。
   *
   * <p>video 是全局模块，没有项目/标段维度，只按类型与发布日期过滤；
   * date 按 gmt_create 的日期部分比较；fileNameList 由 service 补齐（businessType=video）。
   */
  @Select("""
      <script>
      SELECT v.id, v.title, v.type, v.remark, v.gmt_create
      FROM video v
      WHERE v.is_deleted = 0
      <if test="type != null and type != ''">
        AND v.type = #{type}
      </if>
      <if test="date != null">
        AND DATE(v.gmt_create) = #{date}
      </if>
      ORDER BY v.id DESC
      </script>
      """)
  IPage<VideoVo> selectVideoPage(IPage<VideoVo> page,
      @Param("type") String type,
      @Param("date") LocalDate date);
}

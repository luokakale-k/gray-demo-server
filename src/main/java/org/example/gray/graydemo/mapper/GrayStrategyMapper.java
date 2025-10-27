package org.example.gray.graydemo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.gray.graydemo.entity.GrayStrategy;

/**
 * 灰度策略 Mapper
 */
@Mapper
public interface GrayStrategyMapper extends BaseMapper<GrayStrategy> {

    // GrayStrategyMapper.java
    @Select("SELECT MAX(config_version) FROM gray_strategy " +
            "WHERE project_code = #{projectCode} AND target_version = #{targetVersion} AND is_deleted = 0")
    Integer selectMaxConfigVersion(@Param("projectCode") String projectCode,
                                   @Param("targetVersion") String targetVersion);

    /**
     * 查询指定项目和版本号、且审批通过的最新灰度配置
     */
    @Select("SELECT * FROM gray_strategy " +
            "WHERE project_code = #{projectCode} " +
            "AND target_version = #{targetVersion} " +
            "AND approval_status = 'approved' " +
            "AND is_deleted = 0 " +
            "ORDER BY updated_at DESC LIMIT 1")
    GrayStrategy selectApprovedConfig(@Param("projectCode") String projectCode,
                                      @Param("targetVersion") String targetVersion);

}

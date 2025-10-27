package org.example.gray.graydemo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.gray.graydemo.entity.GrayWhitelist;

/**
 * 灰度用户白名单 Mapper
 */
@Mapper
public interface GrayWhitelistMapper extends BaseMapper<GrayWhitelist> {

    /**
     * 判断用户是否存在于白名单中
     * @param projectCode 项目标识
     * @param strategyId  灰度策略ID
     * @param userId      用户ID
     * @return true=存在 / false=不存在
     */
    @Select("SELECT COUNT(1) FROM gray_whitelist " +
            "WHERE project_code = #{projectCode} AND strategy_id = #{strategyId} AND user_id = #{userId}")
    int exists(@Param("projectCode") String projectCode,
               @Param("strategyId") Long strategyId,
               @Param("userId") String userId);
}

package org.example.gray.graydemo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.gray.graydemo.entity.GrayStrategyLog;

/**
 * 灰度配置变更日志 Mapper
 */
@Mapper
public interface GrayStrategyLogMapper extends BaseMapper<GrayStrategyLog> {
}

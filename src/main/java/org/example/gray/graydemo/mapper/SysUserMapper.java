package org.example.gray.graydemo.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.gray.graydemo.model.SysUser;

@Mapper
@DS("sso")
public interface SysUserMapper extends BaseMapper<SysUser> {
}

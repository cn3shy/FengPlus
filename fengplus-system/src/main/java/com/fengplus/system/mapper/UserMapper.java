package com.fengplus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.system.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    List<Map<String, Object>> selectAdminUsers(@Param("keyword") String keyword,
                                               @Param("offset") int offset,
                                               @Param("size") int size);

    long countAdminUsers(@Param("keyword") String keyword);
}

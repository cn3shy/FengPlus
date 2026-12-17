package com.fengplus.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.shop.entity.ExchangeOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ExchangeOrderMapper extends BaseMapper<ExchangeOrder> {

    ExchangeOrder selectByIdForUpdate(@Param("id") Long id);

    List<Map<String, Object>> selectUserOrders(@Param("userId") Long userId,
                                               @Param("offset") int offset,
                                               @Param("size") int size);

    long countUserOrders(@Param("userId") Long userId);

    List<Map<String, Object>> selectAdminOrders(@Param("status") String status,
                                                @Param("keyword") String keyword,
                                                @Param("offset") int offset,
                                                @Param("size") int size);

    long countAdminOrders(@Param("status") String status,
                          @Param("keyword") String keyword);
}

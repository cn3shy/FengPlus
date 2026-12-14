package com.fengplus.system.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserDataMapper {

    @Delete("DELETE mi FROM fp_meal_image mi JOIN fp_meal m ON m.id = mi.meal_id WHERE m.user_id = #{userId}")
    void deleteMealImagesByUser(@Param("userId") Long userId);

    @Delete("DELETE mt FROM fp_meal_item mt JOIN fp_meal m ON m.id = mt.meal_id WHERE m.user_id = #{userId}")
    void deleteMealItemsByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM fp_meal WHERE user_id = #{userId}")
    void deleteMealsByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM fp_user_task WHERE user_id = #{userId}")
    void deleteUserTasksByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM fp_points_log WHERE user_id = #{userId}")
    void deletePointsLogsByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM fp_points_account WHERE user_id = #{userId}")
    void deletePointsAccountByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM fp_exchange_order WHERE user_id = #{userId}")
    void deleteExchangeOrdersByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM fp_ai_usage WHERE user_id = #{userId}")
    void deleteAiUsageByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM fp_file WHERE user_id = #{userId}")
    void deleteFilesByUser(@Param("userId") Long userId);
}

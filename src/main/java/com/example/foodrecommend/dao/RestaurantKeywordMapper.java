package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.RestaurantKeyword;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RestaurantKeywordMapper extends BaseMapper<RestaurantKeyword> {

    @Select("SELECT restaurant_id FROM restaurant_keyword WHERE keyword = #{keyword}")
    List<Long> selectRestaurantIdsByKeyword(@Param("keyword") String keyword);

    @Select("SELECT keyword FROM restaurant_keyword WHERE restaurant_id = #{restaurantId}")
    List<String> selectKeywordsByRestaurantId(@Param("restaurantId") Long restaurantId);
}
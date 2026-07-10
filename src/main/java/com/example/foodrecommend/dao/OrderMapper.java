package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("<script>" +
            "SELECT restaurant_id, COUNT(*) as count FROM `orders` " +
            "WHERE restaurant_id IN " +
            "<foreach item='item' index='index' collection='restaurantIds' open='(' separator=',' close=')'>" +
            "#{item}" +
            "</foreach>" +
            " AND is_deleted = 0" +
            " GROUP BY restaurant_id" +
            "</script>")
    List<Map<String, Object>> countByRestaurantIds(@Param("restaurantIds") java.util.List<Long> restaurantIds);
}
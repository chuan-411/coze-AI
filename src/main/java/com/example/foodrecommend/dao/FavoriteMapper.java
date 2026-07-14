package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Restaurant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {

    @Select("SELECT COUNT(*) FROM favorite WHERE user_id = #{userId} AND restaurant_id = #{restaurantId} AND is_deleted = 0")
    int countByUserAndRestaurant(@Param("userId") Long userId, @Param("restaurantId") Long restaurantId);

    @Select("SELECT COUNT(*) FROM favorite WHERE user_id = #{userId} AND is_deleted = 0")
    int countByUserId(@Param("userId") Long userId);

    @Select("<script>" +
            "SELECT r.* FROM restaurant r " +
            "INNER JOIN favorite f ON r.id = f.restaurant_id " +
            "WHERE f.user_id = #{userId} AND f.is_deleted = 0 " +
            "ORDER BY f.create_time DESC " +
            "<if test=\"offset != null and limit != null\">" +
            "LIMIT #{offset}, #{limit}" +
            "</if>" +
            "</script>")
    List<Restaurant> selectFavoriteRestaurants(@Param("userId") Long userId,
                                                @Param("offset") Integer offset,
                                                @Param("limit") Integer limit);

    @Select("SELECT f.restaurant_id FROM favorite f WHERE f.user_id = #{userId} AND f.is_deleted = 0")
    List<Long> selectFavoriteRestaurantIds(@Param("userId") Long userId);

    @Select("<script>" +
            "SELECT restaurant_id, COUNT(*) as count FROM favorite " +
            "WHERE restaurant_id IN " +
            "<foreach item='item' index='index' collection='restaurantIds' open='(' separator=',' close=')'>" +
            "#{item}" +
            "</foreach>" +
            " AND is_deleted = 0" +
            " GROUP BY restaurant_id" +
            "</script>")
    List<Map<String, Object>> countByRestaurantIds(@Param("restaurantIds") List<Long> restaurantIds);
}
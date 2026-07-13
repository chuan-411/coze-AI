package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    @Select("SELECT r.*, u.username, u.avatar as user_avatar " +
            "FROM review r " +
            "LEFT JOIN `user` u ON r.user_id = u.id " +
            "WHERE r.restaurant_id = #{restaurantId} " +
            "ORDER BY r.create_time DESC")
    List<Review> selectByRestaurantId(@Param("restaurantId") Long restaurantId);

    @Update("UPDATE review SET reply = #{reply}, reply_time = NOW() WHERE id = #{reviewId}")
    int replyReview(@Param("reviewId") Long reviewId, @Param("reply") String reply);

    @Select("SELECT AVG(rating) FROM review WHERE restaurant_id = #{restaurantId}")
    Double selectAvgRating(@Param("restaurantId") Long restaurantId);
}
package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.SeasonRecommendation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SeasonRecommendationMapper extends BaseMapper<SeasonRecommendation> {

    @Select("SELECT * FROM season_recommendation WHERE month_start <= #{month} AND month_end >= #{month} ORDER BY sort_order")
    List<SeasonRecommendation> selectByMonth(@Param("month") Integer month);

    @Select("SELECT DISTINCT season_name FROM season_recommendation")
    List<String> selectDistinctSeasonNames();
}
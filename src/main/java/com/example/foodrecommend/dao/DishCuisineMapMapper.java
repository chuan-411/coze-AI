package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.DishCuisineMap;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DishCuisineMapMapper extends BaseMapper<DishCuisineMap> {

    @Select("SELECT cuisine FROM dish_cuisine_map WHERE dish_name = #{dishName}")
    List<String> selectCuisinesByDishName(@Param("dishName") String dishName);

    @Select("SELECT dish_name FROM dish_cuisine_map GROUP BY dish_name")
    List<String> selectAllDishNames();
}
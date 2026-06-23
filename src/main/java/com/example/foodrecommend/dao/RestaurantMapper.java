package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.Restaurant;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RestaurantMapper extends BaseMapper<Restaurant> {
    // 继承了 BaseMapper，就自动拥有了 save、getById、list、page 等基础方法
    // 暂时不用写任何代码，后面需要复杂查询时再扩展
}
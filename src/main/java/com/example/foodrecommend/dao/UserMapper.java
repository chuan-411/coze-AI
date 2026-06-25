package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    // 继承 BaseMapper 即可，无需额外方法
}
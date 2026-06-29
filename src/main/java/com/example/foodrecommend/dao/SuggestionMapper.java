package com.example.foodrecommend.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.foodrecommend.entity.Suggestion;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SuggestionMapper extends BaseMapper<Suggestion> {
}

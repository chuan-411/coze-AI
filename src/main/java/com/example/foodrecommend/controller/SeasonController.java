package com.example.foodrecommend.controller;

import com.example.foodrecommend.dao.SeasonRecommendationMapper;
import com.example.foodrecommend.entity.SeasonRecommendation;
import com.example.foodrecommend.model.ApiResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/season")
public class SeasonController {

    @Autowired
    private SeasonRecommendationMapper seasonRecommendationMapper;

    @GetMapping("/recommendation")
    public ApiResult<Map<String, Object>> getSeasonRecommendation(
            @RequestParam(required = false) Integer month) {
        if (month == null) {
            month = java.time.LocalDate.now().getMonthValue();
        }
        List<SeasonRecommendation> items = seasonRecommendationMapper.selectByMonth(month);
        if (items.isEmpty()) {
            return ApiResult.success(new LinkedHashMap<>());
        }

        String seasonName = items.get(0).getSeasonName();
        String seasonEmoji = items.get(0).getEmoji();
        String seasonTitle = items.get(0).getTitle();
        String seasonDesc = items.get(0).getDescription();

        List<Map<String, Object>> dishList = items.stream()
                .collect(Collectors.toMap(
                        SeasonRecommendation::getDishName,
                        item -> {
                            Map<String, Object> dish = new LinkedHashMap<>();
                            dish.put("icon", item.getDishIcon());
                            dish.put("name", item.getDishName());
                            dish.put("reason", item.getDishReason());
                            dish.put("sortOrder", item.getSortOrder());
                            return dish;
                        },
                        (existing, replacement) -> existing
                ))
                .values()
                .stream()
                .sorted(Comparator.comparingInt(d -> (Integer) d.get("sortOrder")))
                .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", seasonName);
        result.put("emoji", seasonEmoji);
        result.put("title", seasonTitle);
        result.put("desc", seasonDesc);
        result.put("items", dishList);

        return ApiResult.success(result);
    }

    @GetMapping("/all")
    public ApiResult<List<Map<String, Object>>> getAllSeasonRecommendations() {
        List<String> seasonNames = seasonRecommendationMapper.selectDistinctSeasonNames();
        List<Map<String, Object>> result = seasonNames.stream().map(name -> {
            Map<String, Object> season = new LinkedHashMap<>();
            List<SeasonRecommendation> items = seasonRecommendationMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SeasonRecommendation>()
                            .eq("season_name", name).orderByAsc("sort_order")
            );
            if (!items.isEmpty()) {
                season.put("name", items.get(0).getSeasonName());
                season.put("emoji", items.get(0).getEmoji());
                season.put("title", items.get(0).getTitle());
                season.put("desc", items.get(0).getDescription());
                season.put("items", items.stream().map(item -> {
                    Map<String, Object> dish = new LinkedHashMap<>();
                    dish.put("icon", item.getDishIcon());
                    dish.put("name", item.getDishName());
                    dish.put("reason", item.getDishReason());
                    return dish;
                }).collect(Collectors.toList()));
            }
            return season;
        }).collect(Collectors.toList());
        return ApiResult.success(result);
    }
}
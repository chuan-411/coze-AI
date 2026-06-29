package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.SuggestionMapper;
import com.example.foodrecommend.entity.Suggestion;
import com.example.foodrecommend.model.ApiResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/suggestion")
public class SuggestionController {

    @Autowired
    private SuggestionMapper suggestionMapper;

    private Long getUserId(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        return userId != null ? (Long) userId : null;
    }

    @PostMapping("/submit")
    public ApiResult<?> submitSuggestion(
            @RequestParam String type,
            @RequestParam String title,
            @RequestParam String content,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String userEmail,
            HttpServletRequest request) {

        if (title == null || title.trim().isEmpty()) {
            return ApiResult.error("请输入建议标题");
        }
        if (content == null || content.trim().isEmpty()) {
            return ApiResult.error("请输入建议内容");
        }

        Suggestion suggestion = new Suggestion();
        suggestion.setUserId(getUserId(request));
        suggestion.setUserName(userName);
        suggestion.setUserEmail(userEmail);
        suggestion.setType(type);
        suggestion.setTitle(title);
        suggestion.setContent(content);
        suggestion.setStatus("pending");

        suggestionMapper.insert(suggestion);
        return ApiResult.success("建议提交成功，感谢您的反馈！");
    }

    @GetMapping("/list")
    public ApiResult<List<Suggestion>> getSuggestions(
            @RequestParam(required = false) String status) {
        QueryWrapper<Suggestion> wrapper = new QueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("create_time");
        return ApiResult.success(suggestionMapper.selectList(wrapper));
    }

    @GetMapping("/my")
    public ApiResult<List<Suggestion>> getMySuggestions(HttpServletRequest request) {
        Long userId = getUserId(request);
        QueryWrapper<Suggestion> wrapper = new QueryWrapper<>();
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        wrapper.orderByDesc("create_time");
        return ApiResult.success(suggestionMapper.selectList(wrapper));
    }

    @PutMapping("/{id}/reply")
    public ApiResult<?> replySuggestion(
            @PathVariable Long id,
            @RequestParam String reply,
            @RequestParam(required = false) String status) {
        Suggestion suggestion = suggestionMapper.selectById(id);
        if (suggestion == null) {
            return ApiResult.error("建议不存在");
        }
        suggestion.setReply(reply);
        if (status != null && !status.isEmpty()) {
            suggestion.setStatus(status);
        }
        suggestionMapper.updateById(suggestion);
        return ApiResult.success("回复成功");
    }

    @PutMapping("/{id}/status")
    public ApiResult<?> updateStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        Suggestion suggestion = suggestionMapper.selectById(id);
        if (suggestion == null) {
            return ApiResult.error("建议不存在");
        }
        suggestion.setStatus(status);
        suggestionMapper.updateById(suggestion);
        return ApiResult.success("状态更新成功");
    }
}

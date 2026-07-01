package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.SuggestionMapper;
import com.example.foodrecommend.entity.Suggestion;
import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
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
        return (Long) request.getAttribute("userId");
    }

    @PostMapping("/submit")
    public ApiResult<String> submitSuggestion(
            @Parameter(description = "建议类型", example = "菜品建议") @RequestParam String type,
            @Parameter(description = "标题", example = "增加素食选项") @RequestParam String title,
            @Parameter(description = "内容", example = "建议增加更多素食菜品") @RequestParam String content,
            @Parameter(description = "用户名", example = "张三") @RequestParam(required = false) String userName,
            @Parameter(description = "用户邮箱", example = "zhangsan@example.com") @RequestParam(required = false) String userEmail,
            HttpServletRequest request) {

        if (title == null || title.trim().isEmpty()) {
            return ApiResult.error("请输入建议标题");
        }
        if (content == null || content.trim().isEmpty()) {
            return ApiResult.error("请输入建议内容");
        }

        Long userId = getUserId(request); // 可以为 null

        Suggestion suggestion = new Suggestion();
        suggestion.setUserId(userId);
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
            @Parameter(description = "状态筛选：pending/processed/rejected", example = "pending") @RequestParam(required = false) String status) {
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
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        QueryWrapper<Suggestion> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        return ApiResult.success(suggestionMapper.selectList(wrapper));
    }

    @PutMapping("/{id}/reply")
    public ApiResult<String> replySuggestion(
            @Parameter(description = "建议ID", example = "1") @PathVariable Long id,
            @Parameter(description = "回复内容", example = "感谢建议，我们会考虑") @RequestParam String reply,
            @Parameter(description = "状态", example = "processed") @RequestParam(required = false) String status) {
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
    public ApiResult<String> updateStatus(
            @Parameter(description = "建议ID", example = "1") @PathVariable Long id,
            @Parameter(description = "新状态", example = "processed") @RequestParam String status) {
        Suggestion suggestion = suggestionMapper.selectById(id);
        if (suggestion == null) {
            return ApiResult.error("建议不存在");
        }
        suggestion.setStatus(status);
        suggestionMapper.updateById(suggestion);
        return ApiResult.success("状态更新成功");
    }
}
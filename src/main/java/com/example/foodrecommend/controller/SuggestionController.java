package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.SuggestionMapper;
import com.example.foodrecommend.entity.Suggestion;
import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
/**
 * 建议反馈控制器
 * 提供用户建议的提交、查询（全部、个人）、回复及状态更新等 RESTful API。
 * 提交建议支持匿名（userId 可为 null），查询个人建议需登录。
 * 管理员可查看所有建议并进行回复和状态变更。
 * 
 * ==================== 权限要求 ====================
 * - 提交建议：允许匿名访问（allowAnonymous = true），登录用户会记录用户ID
 * - 查询所有建议：需要 manager 角色（管理员查看）
 * - 查询个人建议：需要 user、manager、boss 角色（仅能查看自己的建议）
 * - 回复建议、更新状态：需要 manager 角色（管理员操作）
 */
@RestController
@RequestMapping("/api/suggestion")
@RequireRole({"user", "manager", "boss"})
public class SuggestionController {
    /**
     * 建议数据访问对象
     */
    @Autowired
    private SuggestionMapper suggestionMapper;
    //提取用户ID
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }
    //接口1：提交建议

    /**
     *
     * @param type 建议类型（可选）
     * @param title 建议标题
     * @param content 建议内容
     * @param userName 用户名
     * @param userEmail 用户邮箱
     * @param request HTTP请求
     * @return ApiResult<String> 提交结果消息
     */
    @PostMapping("/submit")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<String> submitSuggestion(
            @Parameter(description = "建议类型", example = "菜品建议") @RequestParam String type,
            @Parameter(description = "标题", example = "增加素食选项") @RequestParam String title,
            @Parameter(description = "内容", example = "建议增加更多素食菜品") @RequestParam String content,
            @Parameter(description = "用户名", example = "张三") @RequestParam(required = false) String userName,
            @Parameter(description = "用户邮箱", example = "zhangsan@example.com") @RequestParam(required = false) String userEmail,
            HttpServletRequest request) {
        //1.校验标题和内容
        if (title == null || title.trim().isEmpty()) {
            return ApiResult.error("请输入建议标题");
        }
        if (content == null || content.trim().isEmpty()) {
            return ApiResult.error("请输入建议内容");
        }
        //2.获取用户ID
        Long userId = getUserId(request); // 可以为 null
        //3.构建建议对象
        Suggestion suggestion = new Suggestion();
        suggestion.setUserId(userId);
        suggestion.setUserName(userName);
        suggestion.setUserEmail(userEmail);
        suggestion.setType(type);
        suggestion.setTitle(title);
        suggestion.setContent(content);
        suggestion.setStatus("pending");
        suggestion.setCreateTime(java.time.LocalDateTime.now());
        //4.插入数据库
        suggestionMapper.insert(suggestion);
        return ApiResult.success("建议提交成功，感谢您的反馈！");
    }
    //接口2：获取所有建议列表（分页）

    /**
     * 获取所有建议列表（支持分页）
     * 
     * @param status 可选状态筛选
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Suggestion>> 分页建议列表
     */
    @GetMapping("/list")
    @RequireRole("manager")
    public ApiResult<Page<Suggestion>> getSuggestions(
            @Parameter(description = "状态筛选：pending/processed/rejected", example = "pending") @RequestParam(required = false) String status,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        QueryWrapper<Suggestion> wrapper = new QueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("create_time");
        Page<Suggestion> page = new Page<>(pageNum, pageSize);
        suggestionMapper.selectPage(page, wrapper);
        return ApiResult.success(page);
    }
    //接口3：获取当前登录用户提交的所有建议（分页）

    /**
     * 获取当前登录用户提交的所有建议（支持分页）
     * 
     * @param request HTTP请求
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Suggestion>> 用户个人分页建议列表
     */
    @GetMapping("/my")
    public ApiResult<Page<Suggestion>> getMySuggestions(
            HttpServletRequest request,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        QueryWrapper<Suggestion> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        Page<Suggestion> page = new Page<>(pageNum, pageSize);
        suggestionMapper.selectPage(page, wrapper);
        return ApiResult.success(page);
    }
    //接口4：回复建议并可选更新状态

    /**
     *
     * @param id 建议ID
     * @param reply 回复内容
     * @param status 可选新状态
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/{id}/reply")
    @RequireRole("manager")
    public ApiResult<String> replySuggestion(
            @Parameter(description = "建议ID", example = "1") @PathVariable Long id,
            @Parameter(description = "回复内容", example = "感谢建议，我们会考虑") @RequestParam String reply,
            @Parameter(description = "状态", example = "processed") @RequestParam(required = false) String status) {
        //1.查询建议
        Suggestion suggestion = suggestionMapper.selectById(id);
        if (suggestion == null) {
            return ApiResult.error("建议不存在");
        }
        //2.设置回复
        suggestion.setReply(reply);
        //3.更新状态
        if (status != null && !status.isEmpty()) {
            suggestion.setStatus(status);
        }
        //4.设置更新时间
        suggestion.setUpdateTime(java.time.LocalDateTime.now());
        //5.更新数据库
        suggestionMapper.updateById(suggestion);
        return ApiResult.success("回复成功");
    }
    //接口5：单独更新建议状态

    /**
     *
     * @param id 建议ID
     * @param status 新状态
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/{id}/status")
    @RequireRole("manager")
    public ApiResult<String> updateStatus(
            @Parameter(description = "建议ID", example = "1") @PathVariable Long id,
            @Parameter(description = "新状态", example = "processed") @RequestParam String status) {
        Suggestion suggestion = suggestionMapper.selectById(id);
        if (suggestion == null) {
            return ApiResult.error("建议不存在");
        }
        suggestion.setStatus(status);
        suggestion.setUpdateTime(java.time.LocalDateTime.now());
        suggestionMapper.updateById(suggestion);
        return ApiResult.success("状态更新成功");
    }
}
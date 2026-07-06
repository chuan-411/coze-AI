package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.NoticeMapper;
import com.example.foodrecommend.entity.Notice;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.NoticeService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
/**
 * 公开公告控制器
 * 提供无需登录即可访问的公告查询接口，包括：
 * - 获取所有已发布的公告列表（支持分页）
 * - 根据ID获取单条公告详情
 *
 * 该控制器面向所有用户（包括未登录游客），用于在首页或公告栏展示系统通知。
 */
@RestController
@RequestMapping("/api/notices")
public class PublicNoticeController {

    @Autowired
    private NoticeService noticeService;  //公告服务层

    @Autowired
    private NoticeMapper noticeMapper;  //公告数据访问对象
    //接口1：获取已发布的公告列表（分页）

    /**
     * 获取已发布公告列表（支持分页）
     * 
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Notice>> 分页公告列表
     */
    @GetMapping("/public")
    public ApiResult<Page<Notice>> getPublicNotices(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        QueryWrapper<Notice> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.orderByDesc("create_time");
        Page<Notice> page = new Page<>(pageNum, pageSize);
        noticeMapper.selectPage(page, wrapper);
        return ApiResult.success(page);
    }
    //接口2：获取单条公告详情

    /**
     *
     * @param id 公告ID
     * @return ApiResult<Notice> 公告信息，若不存在则返回错误
     */
    @GetMapping("/{id}")
    public ApiResult<Notice> getNoticeById(@PathVariable Long id) {
        //1.查询公告
        Notice notice = noticeService.findById(id);
        //2.检验是否存在
        if (notice == null) {
            return ApiResult.error("公告不存在");
        }
        //3。返回公告信息
        return ApiResult.success(notice);
    }
}
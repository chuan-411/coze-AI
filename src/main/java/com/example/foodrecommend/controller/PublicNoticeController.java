package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.Notice;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.NoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
/**
 * 公开公告控制器
 * 提供无需登录即可访问的公告查询接口，包括：
 * - 获取所有已发布的公告列表
 * - 根据ID获取单条公告详情
 *
 * 该控制器面向所有用户（包括未登录游客），用于在首页或公告栏展示系统通知。
 */
@RestController
@RequestMapping("/api/notices")
public class PublicNoticeController {

    @Autowired
    private NoticeService noticeService;  //公告服务层
    //接口1：获取已发布的公告列表

    /**
     *
     * @return  ApiResult<List<Notice>> 已发布公告列表
     */
    @GetMapping("/public")
    public ApiResult<List<Notice>> getPublicNotices() {
        return ApiResult.success(noticeService.listPublished());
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
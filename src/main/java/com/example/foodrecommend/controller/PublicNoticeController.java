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

@RestController
@RequestMapping("/api/notices")
public class PublicNoticeController {

    @Autowired
    private NoticeService noticeService;

    // 获取已发布的公告列表
    @GetMapping("/public")
    public ApiResult<List<Notice>> getPublicNotices() {
        return ApiResult.success(noticeService.listPublished());
    }

    // 获取单条公告详情
    @GetMapping("/{id}")
    public ApiResult<Notice> getNoticeById(@PathVariable Long id) {
        Notice notice = noticeService.findById(id);
        if (notice == null) {
            return ApiResult.error("公告不存在");
        }
        return ApiResult.success(notice);
    }
}
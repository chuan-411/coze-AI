package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Notice;

import java.util.List;

/**
 * 公告服务接口
 *
 * 定义系统公告相关的业务操作，包括：
 * - 公告的增删改查（管理员后台管理）
 * - 获取已发布的公告列表（供前台展示）
 * - 分页查询公告列表（管理员用）
 */
public interface NoticeService {
    List<Notice> listAll();
    Page<Notice> listAll(Integer pageNum, Integer pageSize);
    Notice findById(Long id);
    void create(Notice notice);
    void update(Notice notice);
    void delete(Long id);
    List<Notice> listPublished();
}
package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Notice;
import java.util.List;
/**
 * 公告服务接口
 *
 * 定义系统公告相关的业务操作，包括：
 * - 公告的增删改查（管理员后台管理）
 * - 获取已发布的公告列表（供前台展示）
 *
 */
public interface NoticeService {
    List<Notice> listAll();  //获取所有公告列表
    Notice findById(Long id);  //根据ID查询公告详情
    void create(Notice notice);  //创建新公告
    void update(Notice notice);  //更新公告
    void delete(Long id);  //删除公告
    List<Notice> listPublished();  //获取所有已发布的公告列表
}
package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.foodrecommend.dao.NoticeMapper;
import com.example.foodrecommend.entity.Notice;
import com.example.foodrecommend.service.NoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NoticeServiceImpl implements NoticeService {

    @Autowired
    private NoticeMapper noticeMapper;

    @Override
    public List<Notice> listAll() {
        return noticeMapper.selectList(null);
    }

    @Override
    public Notice findById(Long id) {
        return noticeMapper.selectById(id);
    }

    @Override
    public void create(Notice notice) {
        noticeMapper.insert(notice);
    }

    @Override
    public void update(Notice notice) {
        noticeMapper.updateById(notice);
    }

    @Override
    public void delete(Long id) {
        noticeMapper.deleteById(id);
    }
    @Override
    public List<Notice> listPublished() {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notice::getStatus, 1)  // 只查询已发布的
                .orderByDesc(Notice::getCreateTime);
        return noticeMapper.selectList(wrapper);
    }
}
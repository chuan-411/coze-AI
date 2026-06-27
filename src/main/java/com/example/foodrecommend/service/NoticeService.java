package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Notice;
import java.util.List;

public interface NoticeService {
    List<Notice> listAll();
    Notice findById(Long id);
    void create(Notice notice);
    void update(Notice notice);
    void delete(Long id);
    List<Notice> listPublished();
}
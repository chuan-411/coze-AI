package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.NoticeMapper;
import com.example.foodrecommend.entity.Notice;
import com.example.foodrecommend.service.NoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
/**
 * 公告服务实现类
 *
 * 实现了 NoticeService 接口中定义的所有公告管理功能，包括：
 * - 查询所有公告（不分状态，用于后台管理）
 * - 根据ID查询公告详情
 * - 创建新公告
 * - 更新公告
 * - 删除公告（物理删除）
 * - 查询已发布的公告列表（用于前台展示）
 *
 * 注意：当前实现使用数字类型（Integer）表示公告状态，其中：
 * - 0 表示"草稿"或"未发布"
 * - 1 表示"已发布"
 * 在 listPublished() 方法中仅查询 status = 1 的记录。
 */
@Service
public class NoticeServiceImpl implements NoticeService {
    // ======================== 依赖注入 ========================

    /**
     * 公告数据访问对象
     * 提供公告表的 CRUD 操作
     */
    @Autowired
    private NoticeMapper noticeMapper;
    // ======================== 业务方法实现 ========================

    /**
     * 获取所有公告列表（不分页，不区分状态）
     *
     * @return 所有公告列表，若无数据则返回空列表
     */
    @Override
    public List<Notice> listAll() {
        return noticeMapper.selectList(null);
    }
    /**
     * 根据ID查询公告详情
     *
     * @param id 公告ID
     * @return 公告对象，若不存在则返回 null
     */
    @Override
    public Notice findById(Long id) {
        return noticeMapper.selectById(id);
    }
    /**
     * 创建新公告
     * @param notice 公告实体（ID 应为 null，由数据库生成）
     * 注意：手动设置创建时间和更新时间，因为项目中未配置 MetaObjectHandler 自动填充
     */
    @Override
    public void create(Notice notice) {
        LocalDateTime now = LocalDateTime.now();
        notice.setCreateTime(now);
        notice.setUpdateTime(now);
        // 默认状态为草稿（0），若未指定则设置为草稿
        if (notice.getStatus() == null) {
            notice.setStatus(0);
        }
        noticeMapper.insert(notice);
    }
    /**
     * 更新公告信息
     *
     * @param notice 包含新数据的公告对象（必须包含 ID）
     * 注意：手动设置更新时间，因为项目中未配置 MetaObjectHandler 自动填充
     */
    @Override
    public void update(Notice notice) {
        notice.setUpdateTime(LocalDateTime.now());
        noticeMapper.updateById(notice);
    }
    /**
     * 删除公告
     *
     * @param id 公告ID
     */
    @Override
    public void delete(Long id) {
        noticeMapper.deleteById(id);
    }
    /**
     * 获取所有已发布的公告列表（按创建时间倒序）
     *
     * @return 已发布的公告列表（按时间降序），若无则返回空列表
     */
    @Override
    public List<Notice> listPublished() {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notice::getStatus, 1)
                .orderByDesc(Notice::getCreateTime);
        return noticeMapper.selectList(wrapper);
    }

    @Override
    public Page<Notice> listAll(Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Notice::getCreateTime);
        Page<Notice> page = new Page<>(pageNum, pageSize);
        noticeMapper.selectPage(page, wrapper);
        return page;
    }
}
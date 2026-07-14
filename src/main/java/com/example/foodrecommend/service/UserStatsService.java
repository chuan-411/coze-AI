package com.example.foodrecommend.service;

import java.util.List;
import java.util.Map;
/**
 * 用户统计服务接口
 *
 * 提供当前登录用户的各种消费行为统计数据，用于个人中心的数据展示和推荐系统画像分析。
 * 数据来源包括用户的历史订单、收藏、评论等行为记录，通过数据分析得出用户的
 * 口味偏好、菜系偏好、消费趋势、支出分布以及个人概览信息。
 *
 */
public interface UserStatsService {
    /**
     * 获取用户的口味偏好数据
     *
     * 根据用户的订单、收藏、评论等行为，分析出用户对不同口味（如辣、甜、清淡等）的偏好程度。
     * 通常返回一组标签化的数据，用于前端绘制雷达图或词云。
     *
     * @param userId 用户ID（必填）
     * @return List<Map<String, Object>> 口味偏好列表，每个Map包含 name 和 value 字段。
     *         若无数据，则返回空列表。
     */
    List<Map<String, Object>> getTastePreferences(Long userId);

    /**
     * 获取用户的菜系偏好统计（指定天数内）
     *
     * 统计用户在最近指定天数内的订单数据，按菜系分组统计订单数量或消费金额占比，
     * 用于展示用户最常光顾的菜系（如川菜、粤菜、日料等）。
     *
     * @param userId 用户ID
     * @param days   统计天数（如 30 表示最近30天），必须大于0
     * @return Map<String, Object> 包含 labels 和 data 的统计数据，若无数据则返回空结构
     */
    Map<String, Object> getCuisinePreferences(Long userId, Integer days);
    /**
     * 获取用户的消费趋势（近期消费金额变化）
     *
     * 返回一段时间内（如最近7天或30天）的每日消费金额，用于展示折线图，
     * 反映用户的消费活跃度和金额波动。
     *
     * @param userId 用户ID
     * @return Map<String, Object> 包含 labels 和 data 的消费趋势数据
     */
    Map<String, Object> getConsumeTrend(Long userId);
    /**
     * 获取用户的支出分布（按品类或餐厅分类）
     *
     * 分析用户的消费金额在不同类别（如菜系、餐厅类型）上的占比，用于展示饼图，
     * 帮助用户了解自己的消费结构。
     *
     * @param userId 用户ID
     * @return List<Map<String, Object>> 支出分布列表，每个Map包含 name 和 value 字段。
     *         若无数据则返回空列表。
     */
    List<Map<String, Object>> getExpenseDistribution(Long userId);
    /**
     * 获取用户的个人统计概览（核心指标汇总）
     *
     * 返回用户在系统中的关键统计指标，包括：
     * - 总订单数
     * - 总消费金额
     * - 平均客单价
     * - 收藏餐厅数
     * - 评论数
     * - 最近消费时间
     * - 注册天数等
     *
     * @param userId 用户ID
     * @return Map<String, Object> 包含各项统计指标的汇总数据，若无数据则返回空Map（或包含默认值）
     */
    Map<String, Object> getSummary(Long userId);
    /**
     * 获取用户的菜系偏好统计（全量数据，不限定天数）
     *
     * 与带天数参数的 getCuisinePreferences(Long userId, Integer days) 功能相同，
     * 但统计范围为用户所有历史订单，不限制时间。
     *
     * @param userId 用户ID
     * @return Map<String, Object> 菜系偏好统计数据
     * @deprecated 建议使用 {@link #getCuisinePreferences(Long userId, Integer days)} 替代，
     *             并传入适当的天数（如 30、90 或 365）。
     */
    Map<String, Object> getCuisinePreferences(Long userId);
}
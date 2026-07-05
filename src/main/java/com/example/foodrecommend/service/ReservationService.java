package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Reservation;
import java.util.List;
/**
 * 预约服务接口
 *
 * 定义餐厅预约相关的业务操作，包括：
 * - 创建预约（用户提交预约申请）
 * - 根据用户ID查询预约列表
 * - 根据餐厅ID查询预约列表（供商户查看）
 * - 更新预约状态（商户确认/取消预约）
 * - 根据ID查询预约详情
 *
 * 预约状态码约定：
 * - 0: 待确认（等待商户处理）
 * - 1: 已确认（商户确认）
 * - 2: 已完成（预约已履约）
 * - 3: 已取消（用户或商户取消）
 *
 * @author (根据实际项目填写)
 * @date 2026-07-04
 */
public interface ReservationService {
    /**
     * 创建预约
     *
     * @param userId         预约用户ID
     * @param restaurantId   目标餐厅ID
     * @param reserveDate    预约日期（格式如 "2026-07-15"）
     * @param reserveTime    预约时间（格式如 "18:30"）
     * @param peopleCount    就餐人数
     * @param contactName    联系人姓名
     * @param contactPhone   联系人电话
     * @param remark         备注（可选）
     * @return 创建成功的预约对象（包含生成的ID和预约号）
     * @throws RuntimeException 若参数无效、用户/餐厅不存在、时间冲突等
     */
    Reservation create(Long userId, Long restaurantId, String reserveDate, String reserveTime,
                       Integer peopleCount, String contactName, String contactPhone, String remark);
    /**
     * 根据用户ID查询该用户的所有预约（按创建时间倒序）
     *
     * @param userId 用户ID
     * @return 用户的所有预约列表，若无则返回空列表
     */
    List<Reservation> findByUserId(Long userId);
    /**
     * 根据餐厅ID查询该餐厅的所有预约（按创建时间倒序）
     *
     * @param restaurantId 餐厅ID
     * @return 该餐厅的所有预约列表，若无则返回空列表
     */
    List<Reservation> findByRestaurantId(Long restaurantId);
    /**
     * 更新预约状态
     * @param id     预约ID
     * @param status 新状态码（0-待确认，1-已确认，2-已完成，3-已取消）
     * @throws RuntimeException 若预约不存在或状态流转非法
     */
    void updateStatus(Long id, Integer status);
    /**
     * 根据ID查询预约详情
     *
     * @param id 预约ID
     * @return 预约对象，若不存在则返回 null
     */
    Reservation findById(Long id);
}
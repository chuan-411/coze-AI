package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Restaurant;
/**
 * 收藏服务接口
 *
 * 定义用户收藏餐厅相关的业务操作，包括：
 * - 添加收藏（用户收藏某餐厅）
 * - 取消收藏（移除已收藏的餐厅）
 * - 查询收藏状态（检查某餐厅是否被当前用户收藏）
 * - 获取用户的收藏列表（支持分页）
 *
 */
public interface FavoriteService {

    /**
     * 添加收藏
     *
     * @param userId       用户ID（不能为空）
     * @param restaurantId 餐厅ID（不能为空）
     * @return true 表示收藏成功，false 表示收藏失败（如已收藏或数据无效）
     */
    boolean addFavorite(Long userId, Long restaurantId);

    /**
     * 取消收藏
     *
     * @param userId       用户ID
     * @param restaurantId 餐厅ID
     * @return true 表示取消成功，false 表示取消失败（如未收藏）
     */
    boolean removeFavorite(Long userId, Long restaurantId);

    /**
     * 检查用户是否已收藏指定餐厅
     *
     * @param userId       用户ID
     * @param restaurantId 餐厅ID
     * @return true 表示已收藏，false 表示未收藏
     */
    boolean isFavorited(Long userId, Long restaurantId);

    /**
     * 获取用户收藏的餐厅列表（分页）
     *
     * @param userId   用户ID
     * @param pageNum  当前页码
     * @param pageSize 每页记录数
     * @return Page<Restaurant> 分页对象，包含餐厅列表和分页信息
     */
    Page<Restaurant> getUserFavorites(Long userId, int pageNum, int pageSize);

    /**
     * 获取用户收藏数量
     *
     * @param userId 用户ID
     * @return 收藏数量
     */
    int getUserFavoriteCount(Long userId);

    /**
     * 获取用户收藏的餐厅ID列表
     *
     * @param userId 用户ID
     * @return 已收藏的餐厅ID列表
     */
    java.util.List<Long> getUserFavoriteRestaurantIds(Long userId);
}
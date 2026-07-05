package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.FavoriteMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.service.FavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
/**
 * 收藏服务实现类
 *
 * 实现了 FavoriteService 接口中定义的所有收藏相关业务逻辑，包括：
 * - 添加收藏（需检查是否已收藏，插入记录并自动设置创建时间）
 * - 取消收藏（根据用户ID和餐厅ID删除记录）
 * - 查询收藏状态（检查是否存在收藏记录）
 * - 分页获取用户的收藏餐厅列表（先查询收藏记录，再关联查询餐厅信息）
 *
 */
@Service
public class FavoriteServiceImpl implements FavoriteService {
    // ======================== 依赖注入 ========================

    /**
     * 收藏数据访问对象
     * 提供收藏表的 CRUD 操作
     */
    @Autowired
    private FavoriteMapper favoriteMapper;
    /**
     * 餐厅数据访问对象
     * 用于分页查询时获取餐厅详情
     */
    @Autowired
    private RestaurantMapper restaurantMapper;
    // ======================== 业务方法实现 ========================

    /**
     * 添加收藏
     *
     * @param userId       用户ID
     * @param restaurantId 餐厅ID
     * @return true 表示收藏成功，false 表示已收藏或插入失败
     */
    @Override
    @Transactional
    public boolean addFavorite(Long userId, Long restaurantId) {
        // 1。检查是否已收藏
        if (isFavorited(userId, restaurantId)) {
            return false;
        }
        //2.构建收藏实体
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setRestaurantId(restaurantId);
        favorite.setCreateTime(LocalDateTime.now());
        //3.插入数据库
        return favoriteMapper.insert(favorite) > 0;
    }
    /**
     * 取消收藏
     *
     * @param userId       用户ID
     * @param restaurantId 餐厅ID
     * @return true 表示取消成功（有记录被删除），false 表示未找到收藏记录
     */
    @Override
    @Transactional
    public boolean removeFavorite(Long userId, Long restaurantId) {
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("restaurant_id", restaurantId);
        return favoriteMapper.delete(wrapper) > 0;
    }
    /**
     * 检查用户是否已收藏指定餐厅
     *
     * @param userId       用户ID
     * @param restaurantId 餐厅ID
     * @return true 表示已收藏，false 表示未收藏或参数无效
     */
    @Override
    public boolean isFavorited(Long userId, Long restaurantId) {
        if (userId == null || restaurantId == null) {
            return false;
        }
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("restaurant_id", restaurantId);
        return favoriteMapper.selectCount(wrapper) > 0;
    }

    /**
     * 获取用户收藏的餐厅列表（分页）
     *
     * @param userId   用户ID
     * @param pageNum  当前页码
     * @param pageSize 每页记录数
     * @return Page<Restaurant> 分页对象，包含当前页的餐厅列表及总记录数
     */
    @Override
    public Page<Restaurant> getUserFavorites(Long userId, int pageNum, int pageSize) {
        //1.查询用户所有收藏（按收藏时间倒序）
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).orderByDesc("create_time");
        List<Favorite> favorites = favoriteMapper.selectList(wrapper);
        //2.提取餐厅ID列表
        List<Long> restaurantIds = favorites.stream()
                .map(Favorite::getRestaurantId)
                .collect(Collectors.toList());
        //3.若收藏为空，返回空分页对象
        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        if (restaurantIds.isEmpty()) {
            return page;
        }
        //4.分页查询餐厅信息
        QueryWrapper<Restaurant> restaurantWrapper = new QueryWrapper<>();
        restaurantWrapper.in("id", restaurantIds);
        return restaurantMapper.selectPage(page, restaurantWrapper);
    }
}
package com.example.foodrecommend.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
/**
 * MyBatis-Plus 配置类
 *
 * 用于配置 MyBatis-Plus 的扩展功能，例如分页插件、性能分析插件、乐观锁插件等。
 * 当前配置主要添加了分页拦截器，使 MyBatis-Plus 支持物理分页 。
 */
@Configuration
public class MybatisPlusConfig {
    /**
     * 创建 MyBatis-Plus 拦截器链 Bean
     *
     * 该方法将分页拦截器添加到拦截器链中，使 MyBatis-Plus 在执行分页查询时，
     * 能够自动在 SQL 语句后追加 LIMIT 子句，实现物理分页。
     *
     * @return MybatisPlusInterceptor 实例
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        // 1. 创建 MyBatis-Plus 拦截器链对象
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 2. 添加分页拦截器，指定数据库类型为 MySQL
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        // 4. 返回配置好的拦截器链
        return interceptor;
    }
}
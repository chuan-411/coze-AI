package com.example.foodrecommend.annotation;

import java.lang.annotation.*;

/**
 * 自定义注解：@RequireRole(角色要求)
 *
 * ==================== 核心功能 ====================
 * 用于标注在 Controller 类或其方法上，声明访问该接口所需要的用户角色。
 * 配合 PermissionInterceptor 拦截器使用，实现基于角色的访问控制（RBAC）。
 *
 * 本项目选择 @RequireRole 的原因：
 * 1. 轻量级，不依赖 Spring Security（减少依赖）
 * 2. 满足 RBAC 基本需求（角色检查）
 * 3. 实现简单，易于理解和维护
 * 4. 可扩展性强（可以增加权限码、层级角色等）
 */

/*
 * @Target：指定注解可以应用的位置
 * 参数说明：
 * - ElementType.METHOD：可以标注在方法上
 * - ElementType.TYPE：可以标注在类、接口、枚举上
 *
 * 设计选择：
 * 同时支持方法级和类级，提供了最大的灵活性。
 * 1. 在类上声明通用权限（如：整个 Controller 都需要 manager 角色）
 * 2. 在方法上声明特殊权限（如：某个方法允许 boss 或 manager 访问）
 */
@Target({ElementType.METHOD, ElementType.TYPE})
/*
  * @Retention：指定注解的保留策略
  *
  * RetentionPolicy.RUNTIME：在运行时保留，可以通过反射读取
  *
  * 为什么选择 RUNTIME？
  *   PermissionInterceptor 在运行时需要读取这个注解，因此必须保留到运行时，否则无法通过反射获取。
 */
@Retention(RetentionPolicy.RUNTIME)
/*
  @Documented：表示该注解会被包含在 JavaDoc 文档中
 * 作用：当生成 API 文档时，这个注解会被包含在文档中，方便其他开发者知道该接口需要什么角色。
 */
@Documented

/*
 *注解接口:RequireRole
 * 使用该注解时，需要指定value属性，即允许访问的角色列表
 * 语法示例：
 *      @RequireRole("manager")
 *      @RequireRole({"manager","boss"})
 */
public @interface RequireRole {
    String[] value();
}
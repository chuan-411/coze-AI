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
 * 3. 方法级注解优先级高于类级注解，可实现细粒度权限控制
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

/**
 * 注解接口:RequireRole
 * 
 * 使用该注解时，需要指定value属性，即允许访问的角色列表。
 * 
 * 语法示例：
 *      @RequireRole("manager")                          // 仅管理员可访问
 *      @RequireRole({"manager","boss"})                 // 管理员或商家可访问
 *      @RequireRole({"user","manager","boss"})          // 普通用户、管理员、商家均可访问
 *      @RequireRole(value = {"user"}, allowAnonymous = true)  // 用户可访问，同时允许匿名访问
 * 
 * 权限继承规则：
 * 1. 若类上标注了 @RequireRole，则该类所有方法默认继承类级权限要求
 * 2. 若方法上标注了 @RequireRole，则方法级权限覆盖类级权限
 * 3. 若方法上标注了 allowAnonymous = true，则该方法允许未登录用户访问，无视类级权限要求
 */
public @interface RequireRole {
    /**
     * 允许访问的角色列表
     * 
     * 支持的角色值：
     * - "user"：普通用户
     * - "boss"：商家用户
     * - "manager"：管理员用户
     * 
     * 用户角色与注解值匹配规则：
     * 1. 用户角色字符串与注解中的角色字符串进行精确匹配
     * 2. 只要用户角色在允许列表中，即可访问（OR逻辑，满足任一即可）
     */
    String[] value();

    /**
     * 是否允许匿名访问
     * 
     * 默认值：false（不允许匿名访问，必须登录并拥有指定角色）
     * 
     * 使用场景：
     * 1. 提交反馈、提交建议等接口，既允许登录用户提交（记录用户信息），也允许匿名用户提交
     * 2. 公共查询接口，允许未登录用户查看基础信息
     * 
     * 注意事项：
     * - allowAnonymous = true 时，即使未携带 Token 也允许访问
     * - 若携带了有效的 Token，仍会进行角色校验（仅当角色不匹配时不拒绝，而是视为匿名用户）
     */
    boolean allowAnonymous() default false;
}
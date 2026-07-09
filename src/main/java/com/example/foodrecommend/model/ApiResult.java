package com.example.foodrecommend.model;

import lombok.Data;
/**
 * 统一API响应结果封装类
 *
 * 用于规范系统中所有Controller接口的返回值格式，使前端能够统一处理成功和失败响应。
 * 采用泛型设计，支持返回任意类型的数据（如实体、列表、分页对象等）。
 *
 * 响应结构包含三个字段：
 * - code: 状态码（200表示成功，500表示失败）
 * - message: 提示信息（成功时为"success"，失败时为具体错误描述）
 * - data: 实际返回的数据（成功时非空，失败时为null）
 *
 * 使用方式：
 * - 成功返回数据：ApiResult.success(data)
 * - 成功返回带消息：ApiResult.success("操作成功", data)
 * - 失败返回错误信息：ApiResult.error("参数错误")
 *
 */
@Data
public class ApiResult<T> {
    // ======================== 成员变量 ========================

    private int code;  //响应状态码
    private String message;  //响应消息
    private T data;  //响应数据
    // ======================== 私有构造器 ========================

    /**
     * 私有构造器，禁止外部直接创建实例，统一通过静态工厂方法创建
     *
     * @param code    状态码
     * @param message 消息
     * @param data    数据
     */
    private ApiResult(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    // ======================== 静态工厂方法 ========================

    /**
     * 创建成功响应（仅包含数据）
     *
     * 使用默认状态码 200，默认消息 "success"
     *
     * @param data 返回的数据（可为 null，但通常业务成功时应有数据）
     * @param <T>  数据类型
     * @return ApiResult<T> 成功响应对象
     */
    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<>(200, "success", data);
    }

    /**
     * 创建成功响应（包含自定义消息和数据）
     *
     * 使用默认状态码 200，允许自定义成功消息（如 "创建成功"、"操作完成"）
     *
     * @param message 自定义成功消息
     * @param data    返回的数据
     * @param <T>     数据类型
     * @return ApiResult<T> 成功响应对象
     */
    public static <T> ApiResult<T> success(String message, T data) {
        return new ApiResult<>(200, message, data);
    }

    /**
     * 创建失败响应（默认状态码 500）
     *
     * 使用状态码 500，message 为具体的错误描述，data 固定为 null
     *
     * @param message 错误描述（如 "用户名已存在"、"订单不存在"）
     * @param <T>     数据类型（通常为 Void，因为失败时无数据）
     * @return ApiResult<T> 失败响应对象（data 为 null）
     */
    public static <T> ApiResult<T> error(String message) {
        return new ApiResult<>(500, message, null);
    }

    /**
     * 创建失败响应（自定义状态码）
     * 
     * 允许自定义状态码，用于特定的错误场景：
     * - 401：未授权（Token 过期或无效）
     * - 403：禁止访问（权限不足）
     * - 404：资源不存在
     * - 400：请求参数错误
     * - 500：服务器内部错误（默认）
     *
     * @param code    状态码
     * @param message 错误描述
     * @param <T>     数据类型
     * @return ApiResult<T> 失败响应对象（data 为 null）
     */
    public static <T> ApiResult<T> error(int code, String message) {
        return new ApiResult<>(code, message, null);
    }

    /**
     * 创建失败响应（自定义状态码和错误数据）
     *
     * 用于需要返回详细错误信息的场景，如参数校验失败时返回字段级别的错误详情。
     *
     * @param code    状态码
     * @param message 错误描述
     * @param data    错误详情数据（如校验错误字段映射）
     * @param <T>     数据类型
     * @return ApiResult<T> 失败响应对象（包含错误详情数据）
     */
    public static <T> ApiResult<T> error(int code, String message, T data) {
        return new ApiResult<>(code, message, data);
    }
}
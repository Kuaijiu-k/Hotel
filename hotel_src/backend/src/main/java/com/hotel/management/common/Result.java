package com.hotel.management.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一响应结果类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    private int code; // 响应码
    private String message; // 响应消息
    private T data; // 响应数据

    /**
     * 成功响应
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(200, "success", data);
    }

    /**
     * 成功响应（带自定义消息）
     */
    public static <T> Result<T> success(T data, String message) {
        return new Result<>(200, message, data);
    }

    /**
     * 成功响应（无数据）
     */
    public static Result<Void> success() {
        return new Result<>(200, "success", null);
    }

    /**
     * 成功响应（仅消息）
     */
    public static Result<Void> success(String message) {
        return new Result<>(200, message, null);
    }

    /**
     * 错误响应
     */
    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null);
    }

    /**
     * 错误响应（默认错误码）
     */
    public static <T> Result<T> error(String message) {
        return new Result<>(400, message, null);
    }

    /**
     * 未授权响应
     */
    public static <T> Result<T> unauthorized() {
        return new Result<>(401, "unauthorized", null);
    }

    /**
     * 禁止访问响应
     */
    public static <T> Result<T> forbidden() {
        return new Result<>(403, "forbidden", null);
    }

    /**
     * 未找到响应
     */
    public static <T> Result<T> notFound() {
        return new Result<>(404, "not found", null);
    }

    /**
     * 服务器错误响应
     */
    public static <T> Result<T> serverError() {
        return new Result<>(500, "server error", null);
    }
}
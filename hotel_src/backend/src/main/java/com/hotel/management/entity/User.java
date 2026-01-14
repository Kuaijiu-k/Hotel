package com.hotel.management.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户实体类
 */
@Data
@TableName("users")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String name;

    private String phone;

    private String email;

    private String identityCard; // 身份证号

    private String avatar; // 头像

    private Integer role; // 1-管理员, 2-普通用户, 3-房东

    private Integer status; // 0-禁用, 1-启用

    private LocalDateTime createdAt; // 创建时间

    private LocalDateTime updatedAt; // 更新时间

    // 用户角色枚举
    public static class Role {
        public static final int ADMIN = 1; // 管理员
        public static final int GUEST = 2; // 普通用户
        public static final int HOST = 3; // 房东
    }

    // 用户状态枚举
    public static class Status {
        public static final int DISABLED = 0; // 禁用
        public static final int ENABLED = 1; // 启用
    }
}
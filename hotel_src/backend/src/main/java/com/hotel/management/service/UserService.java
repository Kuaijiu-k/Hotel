package com.hotel.management.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hotel.management.entity.User;

/**
 * 用户服务接口
 */
public interface UserService extends IService<User> {

    /**
     * 根据用户名查询用户
     */
    User getUserByUsername(String username);

    /**
     * 用户登录
     */
    User login(String username, String password);

    /**
     * 用户注册
     */
    User register(User user);

    /**
     * 修改密码
     */
    boolean changePassword(Long userId, String oldPassword, String newPassword);

    /**
     * 更新用户信息
     */
    boolean updateUserInfo(Long userId, User user);

    /**
     * 修改用户状态
     */
    boolean updateUserStatus(Long userId, Integer status);

    /**
     * 查询用户列表（分页）
     */
    IPage<User> getUserList(Page<User> page, String username, Integer role, Integer status);

    /**
     * 初始化管理员账户
     */
    void initAdminAccount();

    /**
     * 根据角色获取用户列表
     */
    java.util.List<User> getUsersByRole(Integer role);
}
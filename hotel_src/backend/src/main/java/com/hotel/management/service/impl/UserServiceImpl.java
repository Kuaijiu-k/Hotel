package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.User;
import com.hotel.management.exception.BusinessException;
import com.hotel.management.mapper.UserMapper;
import com.hotel.management.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Override
    public User getUserByUsername(String username) {
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", username);
        return baseMapper.selectOne(queryWrapper);
    }

    @Override
    public User login(String username, String password) {
        // 根据用户名查询用户
        User user = getUserByUsername(username);
        
        // 验证用户存在
        if (user == null) {
            throw new BusinessException(1001, "用户不存在");
        }
        
        // 验证用户状态
        if (!user.getStatus().equals(User.Status.ENABLED)) {
            throw new BusinessException(1002, "用户已被禁用");
        }
        
        // 验证密码（明文比对）
        if (!password.equals(user.getPassword())) {
            throw new BusinessException(1003, "密码错误");
        }
        
        // 清除密码信息
        user.setPassword(null);
        
        return user;
    }

    @Override
    @Transactional
    public User register(User user) {
        // 验证用户名唯一性
        User existingUser = getUserByUsername(user.getUsername());
        if (existingUser != null) {
            throw new RuntimeException("用户名已存在");
        }

        // 密码加密（测试环境暂时禁用）
        // user.setPassword(passwordEncoder.encode(user.getPassword()));
        // 测试环境直接使用明文密码
        
        // 设置默认状态为启用
        user.setStatus(User.Status.ENABLED);
        
        // 验证角色是否有效
        if (user.getRole() == null || (user.getRole() != User.Role.GUEST && user.getRole() != User.Role.HOST)) {
            user.setRole(User.Role.GUEST);
        }
        
        // 设置创建和更新时间
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        
        // 保存用户
        baseMapper.insert(user);
        
        // 清除密码信息
        user.setPassword(null);
        
        return user;
    }

    @Override
    @Transactional
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        User user = baseMapper.selectById(userId);
        if (user == null) {
            return false;
        }
        
        // 验证旧密码（明文比对，与注册时不加密保持一致）
        if (!oldPassword.equals(user.getPassword())) {
            return false;
        }
        
        // 更新密码（直接使用明文，不加密）
        User updateUser = new User();
        updateUser.setId(userId);
        updateUser.setPassword(newPassword);
        updateUser.setUpdatedAt(LocalDateTime.now());
        
        return baseMapper.updateById(updateUser) > 0;
    }

    @Override
    @Transactional
    public boolean updateUserInfo(Long userId, User user) {
        User updateUser = new User();
        updateUser.setId(userId);
        updateUser.setName(user.getName());
        updateUser.setPhone(user.getPhone());
        updateUser.setEmail(user.getEmail());
        updateUser.setIdentityCard(user.getIdentityCard());
        updateUser.setAvatar(user.getAvatar());
        updateUser.setUpdatedAt(LocalDateTime.now());
        
        return baseMapper.updateById(updateUser) > 0;
    }

    @Override
    @Transactional
    public boolean updateUserStatus(Long userId, Integer status) {
        User updateUser = new User();
        updateUser.setId(userId);
        updateUser.setStatus(status);
        updateUser.setUpdatedAt(LocalDateTime.now());
        
        return baseMapper.updateById(updateUser) > 0;
    }

    @Override
    public IPage<User> getUserList(Page<User> page, String username, Integer role, Integer status) {
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        
        if (username != null && !username.isEmpty()) {
            queryWrapper.like("username", username);
        }
        
        if (role != null) {
            queryWrapper.eq("role", role);
        }
        
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        
        // 不再限制只查询管理员，返回所有用户
        queryWrapper.orderByDesc("created_at");
        
        IPage<User> userPage = baseMapper.selectPage(page, queryWrapper);
        
        // 清除密码信息
        userPage.getRecords().forEach(user -> user.setPassword(null));
        
        return userPage;
    }

    @Override
    public void initAdminAccount() {
        // 检查是否已有管理员账户
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("role", User.Role.ADMIN);
        Long adminCount = baseMapper.selectCount(queryWrapper);
        
        if (adminCount == 0) {
            // 创建默认管理员账户
            User newAdmin = new User();
            newAdmin.setUsername("admin");
            newAdmin.setPassword(passwordEncoder.encode("admin123"));
            newAdmin.setName("系统管理员");
            newAdmin.setRole(User.Role.ADMIN);
            newAdmin.setStatus(User.Status.ENABLED);
            LocalDateTime now = LocalDateTime.now();
            newAdmin.setCreatedAt(now);
            newAdmin.setUpdatedAt(now);
            
            baseMapper.insert(newAdmin);
        }
    }
    
    @Override
    public java.util.List<User> getUsersByRole(Integer role) {
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("role", role);
        
        java.util.List<User> users = baseMapper.selectList(queryWrapper);
        
        // 清除密码信息
        users.forEach(user -> user.setPassword(null));
        
        return users;
    }
}
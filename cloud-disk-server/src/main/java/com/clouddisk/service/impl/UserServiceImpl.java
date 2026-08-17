package com.clouddisk.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.clouddisk.entity.User;
import com.clouddisk.mapper.UserMapper;
import com.clouddisk.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public User login(String username, String password) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = this.getOne(wrapper);

        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new RuntimeException("账号尚未通过审核，请联系管理员");
        }

        if (password == null || password.isEmpty()) {
            throw new RuntimeException("密码不能为空");
        }

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("密码错误");
        }

        // Clear password before returning
        user.setPassword(null);
        return user;
    }

    @Override
    public User register(String username, String password, String nickname) {
        if (username == null || username.trim().isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        if (password == null || password.length() < 4) {
            throw new RuntimeException("密码至少需要4个字符");
        }

        // Check username uniqueness
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        if (this.count(wrapper) > 0) {
            throw new RuntimeException("用户名已存在");
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null && !nickname.trim().isEmpty() ? nickname.trim() : username.trim());
        user.setSpaceLimit(1073741824L); // 1GB
        user.setUsedSpace(0L);
        user.setStatus(0);
        user.setRole(0);
        this.save(user);

        user.setPassword(null);
        return user;
    }

    private void checkAdmin(Long adminUserId) {
        User admin = this.getById(adminUserId);
        if (admin == null || admin.getRole() == null || admin.getRole() != 1) {
            throw new RuntimeException("无权操作，仅管理员可执行");
        }
    }

    @Override
    public IPage<User> getUnapprovedUsers(int page, int pageSize) {
        Page<User> pageObj = new Page<>(page, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getStatus, 0)
               .orderByDesc(User::getCreateTime);
        IPage<User> result = this.page(pageObj, wrapper);
        for (User u : result.getRecords()) {
            u.setPassword(null);
        }
        return result;
    }

    @Override
    public IPage<User> getApprovedUsers(int page, int pageSize) {
        Page<User> pageObj = new Page<>(page, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getStatus, 1)
               .orderByDesc(User::getCreateTime);
        IPage<User> result = this.page(pageObj, wrapper);
        for (User u : result.getRecords()) {
            u.setPassword(null);
        }
        return result;
    }

    @Override
    public void approveUser(Long adminUserId, Long userId) {
        checkAdmin(adminUserId);
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, userId)
               .set(User::getStatus, 1);
        this.update(wrapper);
    }

    @Override
    public void setUserRole(Long adminUserId, Long userId, Integer role) {
        checkAdmin(adminUserId);
        if (userId.equals(adminUserId)) {
            throw new RuntimeException("不能修改自己的角色");
        }
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, userId)
               .set(User::getRole, role);
        this.update(wrapper);
    }

    @Override
    public void resetUserPassword(Long adminUserId, Long userId, String newPassword) {
        checkAdmin(adminUserId);
        if (newPassword == null || newPassword.length() < 4) {
            throw new RuntimeException("密码至少需要4个字符");
        }
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, userId)
               .set(User::getPassword, passwordEncoder.encode(newPassword));
        this.update(wrapper);
    }

    @Override
    public void deleteUser(Long adminUserId, Long userId) {
        checkAdmin(adminUserId);
        if (userId.equals(adminUserId)) {
            throw new RuntimeException("不能删除自己");
        }
        this.removeById(userId);
    }
}

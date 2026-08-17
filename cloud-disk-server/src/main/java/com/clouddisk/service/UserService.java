package com.clouddisk.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.clouddisk.entity.User;

public interface UserService extends IService<User> {

    User login(String username, String password);

    User register(String username, String password, String nickname);

    IPage<User> getUnapprovedUsers(int page, int pageSize);

    IPage<User> getApprovedUsers(int page, int pageSize);

    void approveUser(Long adminUserId, Long userId);

    void setUserRole(Long adminUserId, Long userId, Integer role);

    void resetUserPassword(Long adminUserId, Long userId, String newPassword);

    void deleteUser(Long adminUserId, Long userId);
}

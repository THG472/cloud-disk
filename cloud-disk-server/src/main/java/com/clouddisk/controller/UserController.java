package com.clouddisk.controller;

import com.clouddisk.dto.LoginDTO;
import com.clouddisk.dto.RegisterDTO;
import com.clouddisk.dto.Result;
import com.clouddisk.entity.User;
import com.clouddisk.service.UserService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/login")
    public Result<User> login(@RequestBody LoginDTO loginDTO) {
        try {
            User user = userService.login(loginDTO.getUsername(), loginDTO.getPassword());
            return Result.success(user);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/register")
    public Result<User> register(@RequestBody RegisterDTO registerDTO) {
        try {
            User user = userService.register(registerDTO.getUsername(), registerDTO.getPassword(), registerDTO.getNickname());
            return Result.success(user);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/info")
    public Result<User> getUserInfo(@RequestParam Long userId) {
        User user = userService.getById(userId);
        if (user != null) {
            user.setPassword(null);
        }
        return Result.success(user);
    }

    // ==================== Admin APIs ====================

    @GetMapping("/unapproved")
    public Result<IPage<User>> getUnapprovedUsers(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int pageSize) {
        try {
            IPage<User> result = userService.getUnapprovedUsers(page, pageSize);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/approved")
    public Result<IPage<User>> getApprovedUsers(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int pageSize) {
        try {
            IPage<User> result = userService.getApprovedUsers(page, pageSize);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/approve")
    public Result<?> approveUser(@RequestParam Long adminUserId,
                                  @RequestParam Long userId) {
        try {
            userService.approveUser(adminUserId, userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/setRole")
    public Result<?> setUserRole(@RequestParam Long adminUserId,
                                  @RequestParam Long userId,
                                  @RequestParam Integer role) {
        try {
            userService.setUserRole(adminUserId, userId, role);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/resetPassword")
    public Result<?> resetPassword(@RequestParam Long adminUserId,
                                    @RequestParam Long userId,
                                    @RequestParam String newPassword) {
        try {
            userService.resetUserPassword(adminUserId, userId, newPassword);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/delete")
    public Result<?> deleteUser(@RequestParam Long adminUserId,
                                 @RequestParam Long userId) {
        try {
            userService.deleteUser(adminUserId, userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}

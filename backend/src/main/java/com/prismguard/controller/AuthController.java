package com.prismguard.controller;

import com.prismguard.dto.ApiResponse;
import com.prismguard.dto.auth.LoginRequest;
import com.prismguard.dto.auth.LoginResponse;
import com.prismguard.dto.auth.UserProfileResponse;
import com.prismguard.entity.UserAccount;
import com.prismguard.service.AuthService;
import com.prismguard.service.CurrentUserService;
import com.prismguard.service.UserService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;
    private final UserService userService;

    public AuthController(AuthService authService, CurrentUserService currentUserService, UserService userService) {
        this.authService = authService;
        this.currentUserService = currentUserService;
        this.userService = userService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Validated @RequestBody LoginRequest request, HttpServletRequest httpServletRequest) {
        String ipAddress = httpServletRequest.getRemoteAddr();
        return ApiResponse.success("登录成功", authService.login(request, ipAddress));
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me() {
        UserAccount user = currentUserService.requireCurrentUser();
        return ApiResponse.success(userService.toProfile(user));
    }
}


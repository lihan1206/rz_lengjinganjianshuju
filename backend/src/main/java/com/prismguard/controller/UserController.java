package com.prismguard.controller;

import com.prismguard.dto.ApiResponse;
import com.prismguard.dto.common.SimpleOptionResponse;
import com.prismguard.dto.auth.UserProfileResponse;
import com.prismguard.entity.UserAccount;
import com.prismguard.service.CurrentUserService;
import com.prismguard.service.SecurityCheckService;
import com.prismguard.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final CurrentUserService currentUserService;
    private final UserService userService;
    private final SecurityCheckService securityCheckService;

    public UserController(CurrentUserService currentUserService, UserService userService, SecurityCheckService securityCheckService) {
        this.currentUserService = currentUserService;
        this.userService = userService;
        this.securityCheckService = securityCheckService;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me() {
        UserAccount user = currentUserService.requireCurrentUser();
        return ApiResponse.success(userService.toProfile(user));
    }

    @GetMapping("/operators")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','AUDITOR')")
    public ApiResponse<List<SimpleOptionResponse>> operators() {
        return ApiResponse.success(securityCheckService.listAllOperatorOptions());
    }
}


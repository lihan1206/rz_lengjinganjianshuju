package com.prismguard.service;

import com.prismguard.config.JwtProperties;
import com.prismguard.dto.auth.LoginRequest;
import com.prismguard.dto.auth.LoginResponse;
import com.prismguard.entity.AuditAction;
import com.prismguard.entity.UserAccount;
import com.prismguard.exception.BusinessException;
import com.prismguard.repository.UserRepository;
import com.prismguard.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final UserService userService;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       JwtProperties jwtProperties,
                       UserService userService,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.userService = userService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request, String ipAddress) {
        UserAccount user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        String token = jwtService.generateToken(user);
        auditLogService.record(user, AuditAction.LOGIN, "login:" + user.getUsername(), ipAddress);
        return LoginResponse.builder()
                .token(token)
                .expiresInMinutes(jwtProperties.getExpirationMinutes())
                .user(userService.toProfile(user))
                .build();
    }
}

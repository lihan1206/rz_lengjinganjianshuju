package com.prismguard.service;

import com.prismguard.dto.auth.UserProfileResponse;
import com.prismguard.dto.common.SimpleOptionResponse;
import com.prismguard.entity.Role;
import com.prismguard.entity.UserAccount;
import com.prismguard.exception.NotFoundException;
import com.prismguard.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse toProfile(UserAccount user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public List<SimpleOptionResponse> listOperatorOptions() {
        return userRepository.findByRoleIn(List.of(Role.ADMIN, Role.OPERATOR))
                .stream()
                .sorted(Comparator.comparing(UserAccount::getId))
                .map(user -> SimpleOptionResponse.builder()
                        .value(String.valueOf(user.getId()))
                        .label(user.getUsername() + "（" + user.getRole().name() + "）")
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UserAccount requireUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("未找到对应的用户"));
    }
}

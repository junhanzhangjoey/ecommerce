package com.junhan.ecommerce_backend.config;

import com.junhan.ecommerce_backend.entity.User;
import com.junhan.ecommerce_backend.repository.UserRepository;
import cn.dev33.satoken.stp.StpInterface;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SaTokenStpInterface implements StpInterface {

    private final UserRepository userRepository;

    public SaTokenStpInterface(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return List.of();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        User user = userRepository.findById(Long.valueOf(loginId.toString()))
                .orElseThrow(() -> new RuntimeException("User not found"));

        return List.of(user.getRole());
    }
}
package com.junhan.ecommerce_backend.controller;

import com.junhan.ecommerce_backend.dto.LoginRequest;
import com.junhan.ecommerce_backend.dto.RegisterRequest;
import com.junhan.ecommerce_backend.entity.User;
import com.junhan.ecommerce_backend.repository.UserRepository;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public User register(@RequestBody RegisterRequest request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new RuntimeException("Username already exists");
        }

        if (!Set.of("BUYER", "SELLER", "ADMIN").contains(request.getRole())) {
            throw new RuntimeException("Invalid role");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setEmail(request.getEmail());

        return userRepository.save(user);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Bad credentials");
        }

        StpUtil.login(user.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("tokenName", StpUtil.getTokenName());
        result.put("token", StpUtil.getTokenValue());
        result.put("userId", StpUtil.getLoginIdAsLong());
        result.put("role", user.getRole());
        return result;
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        StpUtil.checkLogin();

        Map<String, Object> result = new HashMap<>();
        result.put("userId", StpUtil.getLoginIdAsLong());
        return result;
    }
}
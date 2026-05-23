package com.deepresearch.backend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepresearch.backend.entity.User;
import com.deepresearch.backend.repository.UserMapper;
import com.deepresearch.backend.util.JwtUtil;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserMapper userMapper;

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    @Data
    public static class RegisterRequest {
        private String username;
        private String email;
        private String password;
    }

    @PostMapping("/login")
    public Mono<ResponseEntity<Map<String, Object>>> login(@RequestBody LoginRequest req) {
        return Mono.fromCallable(() -> {
            User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
            if (user == null || !hashPassword(req.getPassword()).equals(user.getHashedPassword())) {
                return ResponseEntity.status(401).body(Map.of("error", "用户名或密码错误"));
            }
            String token = JwtUtil.generateToken(user.getId(), user.getUsername());
            return ResponseEntity.ok(Map.of("token", token, "username", user.getUsername(), "userId", user.getId()));
        });
    }

    @PostMapping("/register")
    public Mono<ResponseEntity<Map<String, Object>>> register(@RequestBody RegisterRequest req) {
        return Mono.fromCallable(() -> {
            User existing = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
            if (existing != null) {
                return ResponseEntity.badRequest().body(Map.of("error", "用户名已存在"));
            }
            User user = new User();
            user.setUsername(req.getUsername());
            user.setEmail(req.getEmail() != null ? req.getEmail() : "");
            user.setHashedPassword(hashPassword(req.getPassword()));
            user.setCreatedAt(LocalDateTime.now());
            userMapper.insert(user);
            String token = JwtUtil.generateToken(user.getId(), user.getUsername());
            return ResponseEntity.ok(Map.of("token", token, "username", user.getUsername(), "userId", user.getId()));
        });
    }

    @GetMapping("/me")
    public Mono<ResponseEntity<Map<String, Object>>> me(ServerWebExchange exchange) {
        return Mono.fromCallable(() -> {
            String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.<String, Object>of("error", "未授权"));
            }
            String token = authHeader.substring(7);
            try {
                Long userId = JwtUtil.getUserId(token);
                String username = JwtUtil.getUsername(token);
                return ResponseEntity.ok(Map.of("userId", userId, "username", username));
            } catch (Exception e) {
                return ResponseEntity.status(401).body(Map.<String, Object>of("error", "Token无效"));
            }
        });
    }

    private String hashPassword(String password) {
        return DigestUtils.md5DigestAsHex(("salt_" + password).getBytes(StandardCharsets.UTF_8));
    }
}

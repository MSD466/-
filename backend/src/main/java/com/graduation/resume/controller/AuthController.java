package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.security.UserContext;
import com.graduation.resume.service.AuthService;
import com.graduation.resume.service.DeepSeekClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService authService;
    private final DeepSeekClient deepSeekClient;

    public AuthController(AuthService authService, DeepSeekClient deepSeekClient) {
        this.authService = authService;
        this.deepSeekClient = deepSeekClient;
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        return Result.ok(Map.of(
                "status", "UP",
                "deepseekConfigured", deepSeekClient.isConfigured()
        ));
    }

    @PostMapping("/auth/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return Result.ok(authService.login(body.get("username"), body.get("password")));
    }

    @PostMapping("/auth/send-code")
    public Result<Map<String, Object>> sendCode(@RequestBody Map<String, String> body) {
        return Result.ok("验证码已发送", authService.sendRegisterSmsCode(body.get("phone")));
    }

    @PostMapping("/auth/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        return Result.ok(authService.registerByPhone(
                body.get("phone"),
                body.get("smsCode"),
                body.get("password"),
                body.get("realName"),
                body.get("email"),
                body.get("role")
        ));
    }

    @GetMapping("/auth/me")
    public Result<UserContext.LoginUser> me() {
        return Result.ok(UserContext.get());
    }
}

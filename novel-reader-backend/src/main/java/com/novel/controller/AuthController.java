package com.novel.controller;

import com.novel.common.Result;
import com.novel.dto.LoginDTO;
import com.novel.dto.LoginVO;
import com.novel.dto.RegisterDTO;
import com.novel.dto.SocialLoginDTO;
import com.novel.dto.UserVO;
import com.novel.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证管理", description = "用户注册登录相关接口")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthService authService;
    
    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return Result.success();
    }
    
    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        LoginVO vo = authService.login(dto);
        return Result.success(vo);
    }
    
    @Operation(summary = "第三方登录")
    @PostMapping("/social-login")
    public Result<LoginVO> socialLogin(@Valid @RequestBody SocialLoginDTO dto) {
        LoginVO vo = authService.socialLogin(dto);
        return Result.success(vo);
    }
    
    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public Result<UserVO> getCurrentUser() {
        UserVO vo = authService.getCurrentUser();
        return Result.success(vo);
    }
}

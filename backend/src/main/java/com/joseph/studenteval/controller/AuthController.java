package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.AuthDtos.ChangePasswordRequest;
import com.joseph.studenteval.dto.AuthDtos.LoginRequest;
import com.joseph.studenteval.dto.AuthDtos.LoginResponse;
import com.joseph.studenteval.dto.OrgDtos.UserView;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.mapper.DtoMapper;
import com.joseph.studenteval.security.JwtService;
import com.joseph.studenteval.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        User user = authService.authenticate(request.username(), request.password());
        return new LoginResponse(jwtService.generate(user), DtoMapper.toUserView(user));
    }

    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal User user) {
        return DtoMapper.toUserView(user);
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(@AuthenticationPrincipal User user,
                                              @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(user, request.oldPassword(), request.newPassword());
        return Map.of("message", "Password updated");
    }
}

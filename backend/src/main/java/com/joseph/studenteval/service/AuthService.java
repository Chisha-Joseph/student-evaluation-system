package com.joseph.studenteval.service;

import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.exception.BusinessException;
import com.joseph.studenteval.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public User authenticate(String username, String rawPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("Invalid username or password"));
        if (!user.isEnabled()) {
            throw new BusinessException("This account has been disabled");
        }
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new BusinessException("Invalid username or password");
        }
        return user;
    }

    @Transactional
    public void changePassword(User user, String oldPassword, String newPassword) {
        User managed = userRepository.findById(user.getId())
                .orElseThrow(() -> new BusinessException("User not found"));
        if (!passwordEncoder.matches(oldPassword, managed.getPassword())) {
            throw new BusinessException("The current password is incorrect");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("The new password must be at least 6 characters");
        }
        managed.setPassword(passwordEncoder.encode(newPassword));
    }
}

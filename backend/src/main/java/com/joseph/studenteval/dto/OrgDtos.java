package com.joseph.studenteval.dto;

import com.joseph.studenteval.entity.Role;

import java.math.BigDecimal;

/**
 * Read models of the organisation: users, majors, classes and scoring categories.
 */
public final class OrgDtos {

    private OrgDtos() {
    }

    public record UserView(
            Long id,
            String username,
            String realName,
            Role role,
            String studentNo,
            Long majorId,
            String majorName,
            Long classId,
            String className,
            String email,
            boolean enabled) {
    }

    public record UserRequest(
            String username,
            String password,
            String realName,
            Role role,
            String studentNo,
            Long majorId,
            Long classId,
            String email,
            Boolean enabled) {
    }

    public record MajorRequest(String code, String name) {
    }

    public record MajorView(Long id, String code, String name, long classCount) {
    }

    public record ClassRequest(String name, String grade, Long majorId, Long advisorId, Long representativeId) {
    }

    public record ClassView(
            Long id,
            String name,
            String grade,
            Long majorId,
            String majorName,
            Long advisorId,
            String advisorName,
            Long representativeId,
            String representativeName,
            long studentCount) {
    }

    public record CategoryRequest(
            String name,
            String type,
            BigDecimal defaultPoints,
            BigDecimal weight,
            String description,
            Boolean active) {
    }

    public record CategoryView(
            Long id,
            String name,
            String type,
            BigDecimal defaultPoints,
            BigDecimal weight,
            String description,
            boolean active) {
    }
}

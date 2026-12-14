package com.joseph.studenteval.mapper;

import com.joseph.studenteval.dto.ApplicationDtos.ApplicationView;
import com.joseph.studenteval.dto.OrgDtos.ClassView;
import com.joseph.studenteval.dto.OrgDtos.CategoryView;
import com.joseph.studenteval.dto.OrgDtos.MajorView;
import com.joseph.studenteval.dto.OrgDtos.UserView;
import com.joseph.studenteval.entity.ApplicationStatus;
import com.joseph.studenteval.entity.BonusApplication;
import com.joseph.studenteval.entity.ClassGroup;
import com.joseph.studenteval.entity.EvaluationCategory;
import com.joseph.studenteval.entity.Major;
import com.joseph.studenteval.entity.User;

/**
 * Converts entities into the flat read models returned by the API.
 * Keeping the mapping here means entity relations never leak into JSON.
 */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserView toUserView(User user) {
        return new UserView(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getRole(),
                user.getStudentNo(),
                user.getMajor() == null ? null : user.getMajor().getId(),
                user.getMajor() == null ? null : user.getMajor().getName(),
                user.getClassGroup() == null ? null : user.getClassGroup().getId(),
                user.getClassGroup() == null ? null : user.getClassGroup().getName(),
                user.getEmail(),
                user.isEnabled());
    }

    public static MajorView toMajorView(Major major, long classCount) {
        return new MajorView(major.getId(), major.getCode(), major.getName(), classCount);
    }

    public static ClassView toClassView(ClassGroup group, long studentCount) {
        return new ClassView(
                group.getId(),
                group.getName(),
                group.getGrade(),
                group.getMajor() == null ? null : group.getMajor().getId(),
                group.getMajor() == null ? null : group.getMajor().getName(),
                group.getAdvisor() == null ? null : group.getAdvisor().getId(),
                group.getAdvisor() == null ? null : group.getAdvisor().getRealName(),
                group.getRepresentative() == null ? null : group.getRepresentative().getId(),
                group.getRepresentative() == null ? null : group.getRepresentative().getRealName(),
                studentCount);
    }

    public static CategoryView toCategoryView(EvaluationCategory category) {
        return new CategoryView(
                category.getId(),
                category.getName(),
                category.getType().name(),
                category.getDefaultPoints(),
                category.getWeight(),
                category.getDescription(),
                category.isActive());
    }

    public static ApplicationView toApplicationView(BonusApplication app) {
        User student = app.getStudent();
        return new ApplicationView(
                app.getId(),
                student.getId(),
                student.getRealName(),
                student.getStudentNo(),
                student.getClassGroup() == null ? null : student.getClassGroup().getId(),
                student.getClassGroup() == null ? null : student.getClassGroup().getName(),
                app.getCategory().getId(),
                app.getCategory().getName(),
                app.getTitle(),
                app.getDescription(),
                app.getRequestedPoints(),
                app.getApprovedPoints(),
                app.getAttachmentUrl(),
                app.getAttachmentName(),
                app.getSemester(),
                app.getStatus(),
                statusLabel(app.getStatus()),
                app.getRepComment(),
                app.getRepReviewer() == null ? null : app.getRepReviewer().getRealName(),
                app.getRepReviewedAt(),
                app.getAdvisorComment(),
                app.getAdvisorReviewer() == null ? null : app.getAdvisorReviewer().getRealName(),
                app.getAdvisorReviewedAt(),
                app.getCreatedAt(),
                app.getUpdatedAt());
    }

    public static String statusLabel(ApplicationStatus status) {
        return switch (status) {
            case PENDING_REP -> "Pending class review";
            case RETURNED -> "Returned for revision";
            case REP_APPROVED -> "Approved by class rep (awaiting advisor)";
            case REP_REJECTED -> "Rejected by class rep";
            case ADVISOR_APPROVED -> "Approved (final)";
            case ADVISOR_REJECTED -> "Rejected by advisor";
        };
    }
}

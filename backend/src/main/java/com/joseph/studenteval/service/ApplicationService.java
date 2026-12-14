package com.joseph.studenteval.service;

import com.joseph.studenteval.dto.ApplicationDtos.ApplicationRequest;
import com.joseph.studenteval.dto.ApplicationDtos.ApplicationView;
import com.joseph.studenteval.entity.*;
import com.joseph.studenteval.exception.BusinessException;
import com.joseph.studenteval.mapper.DtoMapper;
import com.joseph.studenteval.repository.BonusApplicationRepository;
import com.joseph.studenteval.repository.EvaluationCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Student side of the workflow: submit, edit-and-resubmit, and track status.
 */
@Service
@Transactional
public class ApplicationService {

    private final BonusApplicationRepository applicationRepository;
    private final EvaluationCategoryRepository categoryRepository;

    public ApplicationService(BonusApplicationRepository applicationRepository,
                              EvaluationCategoryRepository categoryRepository) {
        this.applicationRepository = applicationRepository;
        this.categoryRepository = categoryRepository;
    }

    public ApplicationView create(User student, ApplicationRequest request) {
        EvaluationCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException("The selected category does not exist"));
        if (category.getType() != EvaluationCategory.CategoryType.BONUS) {
            throw new BusinessException("Only bonus categories can be applied for");
        }
        if (!category.isActive()) {
            throw new BusinessException("This category is no longer open for applications");
        }

        BonusApplication app = new BonusApplication();
        app.setStudent(student);
        applyEditableFields(app, category, request);
        app.setStatus(ApplicationStatus.PENDING_REP);
        applicationRepository.save(app);
        return DtoMapper.toApplicationView(app);
    }

    /**
     * A returned application can be corrected and sent back to the first tier.
     * Everything else is read-only for the student.
     */
    public ApplicationView resubmit(User student, Long id, ApplicationRequest request) {
        BonusApplication app = requireOwned(student, id);
        if (app.getStatus() != ApplicationStatus.RETURNED) {
            throw new BusinessException("Only an application returned for revision can be edited");
        }
        EvaluationCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException("The selected category does not exist"));
        applyEditableFields(app, category, request);
        app.setStatus(ApplicationStatus.PENDING_REP);
        // The previous tier-1 decision no longer applies, only the audit log keeps it
        app.setRepReviewedAt(null);
        app.setRepReviewer(null);
        app.setRepComment(null);
        return DtoMapper.toApplicationView(app);
    }

    private void applyEditableFields(BonusApplication app, EvaluationCategory category, ApplicationRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new BusinessException("A title is required");
        }
        if (request.requestedPoints() == null || request.requestedPoints().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Requested points must be greater than zero");
        }
        if (request.semester() == null || request.semester().isBlank()) {
            throw new BusinessException("Semester is required");
        }
        app.setCategory(category);
        app.setTitle(request.title().trim());
        app.setDescription(request.description());
        app.setRequestedPoints(request.requestedPoints());
        app.setSemester(request.semester().trim());
        app.setAttachmentUrl(request.attachmentUrl());
        app.setAttachmentName(request.attachmentName());
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> listMine(User student, String semester) {
        List<BonusApplication> list = (semester == null || semester.isBlank())
                ? applicationRepository.findByStudentIdOrderByCreatedAtDesc(student.getId())
                : applicationRepository.findByStudentIdAndSemesterOrderByCreatedAtDesc(student.getId(), semester);
        return list.stream().map(DtoMapper::toApplicationView).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationView get(User requester, Long id) {
        BonusApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Application not found"));
        if (!canView(requester, app)) {
            throw new BusinessException("You are not allowed to view this application");
        }
        return DtoMapper.toApplicationView(app);
    }

    private boolean canView(User user, BonusApplication app) {
        return switch (user.getRole()) {
            case ADMIN -> true;
            case STUDENT -> app.getStudent().getId().equals(user.getId());
            case REP -> app.getStudent().getClassGroup() != null
                    && app.getStudent().getClassGroup().getRepresentative() != null
                    && app.getStudent().getClassGroup().getRepresentative().getId().equals(user.getId());
            case ADVISOR -> app.getStudent().getClassGroup() != null
                    && app.getStudent().getClassGroup().getAdvisor() != null
                    && app.getStudent().getClassGroup().getAdvisor().getId().equals(user.getId());
        };
    }

    public void delete(User student, Long id) {
        BonusApplication app = requireOwned(student, id);
        if (app.getStatus() != ApplicationStatus.PENDING_REP && app.getStatus() != ApplicationStatus.RETURNED) {
            throw new BusinessException("An application already under review cannot be deleted");
        }
        applicationRepository.delete(app);
    }

    private BonusApplication requireOwned(User student, Long id) {
        BonusApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Application not found"));
        if (!app.getStudent().getId().equals(student.getId())) {
            throw new BusinessException("This application does not belong to you");
        }
        return app;
    }
}

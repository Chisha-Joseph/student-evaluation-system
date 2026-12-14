package com.joseph.studenteval.service;

import com.joseph.studenteval.dto.ApplicationDtos.ApplicationView;
import com.joseph.studenteval.dto.ApplicationDtos.BatchReviewRequest;
import com.joseph.studenteval.dto.ApplicationDtos.ReviewLogView;
import com.joseph.studenteval.dto.ApplicationDtos.ReviewRequest;
import com.joseph.studenteval.entity.*;
import com.joseph.studenteval.exception.BusinessException;
import com.joseph.studenteval.mapper.DtoMapper;
import com.joseph.studenteval.repository.BonusApplicationRepository;
import com.joseph.studenteval.repository.ReviewLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The two-tier review engine.
 *
 * <p>Tier 1 — the class representative confirms that the evidence belongs to a
 * student of their own class. Tier 2 — the advisor confirms the final points.
 * Every transition is written to {@code review_log} for traceability.</p>
 */
@Service
@Transactional
public class ReviewService {

    private final BonusApplicationRepository applicationRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final ScopeService scopeService;

    public ReviewService(BonusApplicationRepository applicationRepository,
                         ReviewLogRepository reviewLogRepository,
                         ScopeService scopeService) {
        this.applicationRepository = applicationRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.scopeService = scopeService;
    }

    // ------------------------------------------------------------- queries
    @Transactional(readOnly = true)
    public List<ApplicationView> listFirstTier(User reviewer, ApplicationStatus status) {
        ApplicationStatus target = status == null ? ApplicationStatus.PENDING_REP : status;
        List<Long> classIds = scopeService.visibleClassIds(reviewer);
        if (classIds.isEmpty()) {
            return List.of();
        }
        return applicationRepository.findByStudent_ClassGroup_IdInAndStatusOrderByCreatedAtAsc(classIds, target)
                .stream().map(DtoMapper::toApplicationView).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> listSecondTier(User reviewer, ApplicationStatus status) {
        ApplicationStatus target = status == null ? ApplicationStatus.REP_APPROVED : status;
        List<Long> classIds = scopeService.visibleClassIds(reviewer);
        if (classIds.isEmpty()) {
            return List.of();
        }
        return applicationRepository.findByStudent_ClassGroup_IdInAndStatusOrderByCreatedAtAsc(classIds, target)
                .stream().map(DtoMapper::toApplicationView).toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewLogView> logs(Long applicationId) {
        return reviewLogRepository.findByApplicationIdOrderByCreatedAtAsc(applicationId).stream()
                .map(log -> new ReviewLogView(
                        log.getStage().name(),
                        log.getAction(),
                        log.getComment(),
                        log.getReviewer() == null ? null : log.getReviewer().getRealName(),
                        log.getCreatedAt()))
                .toList();
    }

    // --------------------------------------------------------- first tier
    public ApplicationView firstTier(User representative, Long id, ReviewRequest request) {
        BonusApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Application not found"));

        if (app.getStudent().getClassGroup() == null) {
            throw new BusinessException("The applicant is not linked to a class");
        }
        Long classId = app.getStudent().getClassGroup().getId();
        scopeService.requireClassVisible(representative, classId);

        if (app.getStatus() != ApplicationStatus.PENDING_REP) {
            throw new BusinessException("This application is no longer waiting for class review");
        }

        String action = normalizeAction(request.action());
        requireCommentWhenReturned(action, request.comment());
        switch (action) {
            case "APPROVE" -> {
                app.setStatus(ApplicationStatus.REP_APPROVED);
                app.setApprovedPoints(null);
            }
            case "REJECT" -> app.setStatus(ApplicationStatus.REP_REJECTED);
            case "RETURN" -> app.setStatus(ApplicationStatus.RETURNED);
            default -> throw new BusinessException("Unknown review action: " + request.action());
        }
        app.setRepComment(request.comment());
        app.setRepReviewer(representative);
        app.setRepReviewedAt(LocalDateTime.now());

        writeLog(app, ReviewLog.Stage.FIRST, action, request.comment(), representative);
        return DtoMapper.toApplicationView(app);
    }

    // -------------------------------------------------------- second tier
    public ApplicationView secondTier(User advisor, Long id, ReviewRequest request) {
        BonusApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Application not found"));

        Long classId = app.getStudent().getClassGroup() == null
                ? null : app.getStudent().getClassGroup().getId();
        if (classId == null) {
            throw new BusinessException("The applicant is not linked to a class");
        }
        scopeService.requireClassVisible(advisor, classId);

        if (app.getStatus() != ApplicationStatus.REP_APPROVED
                && app.getStatus() != ApplicationStatus.REP_REJECTED) {
            throw new BusinessException("This application has not been reviewed by the class representative yet");
        }

        String action = normalizeAction(request.action());
        requireCommentWhenReturned(action, request.comment());
        switch (action) {
            case "APPROVE" -> {
                BigDecimal points = request.approvedPoints() == null
                        ? app.getRequestedPoints()
                        : request.approvedPoints();
                if (points.compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException("Approved points cannot be negative");
                }
                if (points.compareTo(app.getRequestedPoints()) > 0) {
                    throw new BusinessException("Approved points cannot exceed the requested points");
                }
                app.setStatus(ApplicationStatus.ADVISOR_APPROVED);
                app.setApprovedPoints(points);
            }
            case "REJECT" -> {
                app.setStatus(ApplicationStatus.ADVISOR_REJECTED);
                app.setApprovedPoints(null);
            }
            case "RETURN" -> {
                app.setStatus(ApplicationStatus.RETURNED);
                app.setApprovedPoints(null);
            }
            default -> throw new BusinessException("Unknown review action: " + request.action());
        }
        app.setAdvisorComment(request.comment());
        app.setAdvisorReviewer(advisor);
        app.setAdvisorReviewedAt(LocalDateTime.now());

        writeLog(app, ReviewLog.Stage.SECOND, action, request.comment(), advisor);
        return DtoMapper.toApplicationView(app);
    }

    /**
     * Batch confirmation — the advisor selects several first-tier approvals and
     * confirms them in one click.
     */
    public int batchSecondTier(User advisor, BatchReviewRequest request) {
        if (request.ids() == null || request.ids().isEmpty()) {
            throw new BusinessException("Select at least one application");
        }
        List<Long> skipped = new ArrayList<>();
        int processed = 0;
        for (Long id : request.ids()) {
            try {
                secondTier(advisor, id, new ReviewRequest(request.action(), request.comment(), null));
                processed++;
            } catch (BusinessException ex) {
                skipped.add(id);
            }
        }
        if (processed == 0) {
            throw new BusinessException("None of the selected applications could be processed");
        }
        return processed;
    }

    private void writeLog(BonusApplication app, ReviewLog.Stage stage, String action, String comment, User reviewer) {
        ReviewLog log = new ReviewLog();
        log.setApplication(app);
        log.setStage(stage);
        log.setAction(action);
        log.setComment(comment);
        log.setReviewer(reviewer);
        reviewLogRepository.save(log);
    }

    private String normalizeAction(String action) {
        if (action == null) {
            throw new BusinessException("A review action is required");
        }
        String upper = action.trim().toUpperCase();
        if (!List.of("APPROVE", "REJECT", "RETURN").contains(upper)) {
            throw new BusinessException("Action must be APPROVE, REJECT or RETURN");
        }
        return upper;
    }

    /** A returned application must tell the student what to fix. */
    private void requireCommentWhenReturned(String action, String comment) {
        if ("RETURN".equals(action) && (comment == null || comment.isBlank())) {
            throw new BusinessException("A comment is required when returning an application");
        }
    }
}

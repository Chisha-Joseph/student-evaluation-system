package com.joseph.studenteval.service;

import com.joseph.studenteval.dto.ScoreDtos.*;
import com.joseph.studenteval.entity.*;
import com.joseph.studenteval.exception.BusinessException;
import com.joseph.studenteval.mapper.DtoMapper;
import com.joseph.studenteval.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Score calculation, ranking and statistics.
 *
 * <p>Total score = base score + approved bonus points − deduction points.
 * The rule is implemented once, in {@link #computeRows}, and reused by every
 * ranking and export so the numbers can never disagree.</p>
 */
@Service
@Transactional
public class ScoreService {

    private final UserRepository userRepository;
    private final ClassGroupRepository classGroupRepository;
    private final BaseScoreRepository baseScoreRepository;
    private final DeductionRecordRepository deductionRepository;
    private final BonusApplicationRepository applicationRepository;
    private final EvaluationCategoryRepository categoryRepository;
    private final ScopeService scopeService;

    public ScoreService(UserRepository userRepository,
                        ClassGroupRepository classGroupRepository,
                        BaseScoreRepository baseScoreRepository,
                        DeductionRecordRepository deductionRepository,
                        BonusApplicationRepository applicationRepository,
                        EvaluationCategoryRepository categoryRepository,
                        ScopeService scopeService) {
        this.userRepository = userRepository;
        this.classGroupRepository = classGroupRepository;
        this.baseScoreRepository = baseScoreRepository;
        this.deductionRepository = deductionRepository;
        this.applicationRepository = applicationRepository;
        this.categoryRepository = categoryRepository;
        this.scopeService = scopeService;
    }

    // ---------------------------------------------------------- base score
    public void saveBaseScores(User operator, List<BaseScoreRequest> requests) {
        for (BaseScoreRequest request : requests) {
            User student = userRepository.findById(request.studentId())
                    .orElseThrow(() -> new BusinessException("Student not found: " + request.studentId()));
            if (student.getRole() != Role.STUDENT) {
                throw new BusinessException(student.getRealName() + " is not a student account");
            }
            if (student.getClassGroup() == null) {
                throw new BusinessException(student.getRealName() + " is not linked to a class");
            }
            scopeService.requireClassVisible(operator, student.getClassGroup().getId());

            BaseScore score = baseScoreRepository
                    .findByStudentIdAndSemester(student.getId(), request.semester())
                    .orElseGet(BaseScore::new);
            score.setStudent(student);
            score.setSemester(request.semester());
            score.setAcademicScore(request.academicScore() == null ? BigDecimal.ZERO : request.academicScore());
            score.setRemark(request.remark());
            score.setEnteredBy(operator);
            score.setEnteredAt(LocalDateTime.now());
            baseScoreRepository.save(score);
        }
    }

    @Transactional(readOnly = true)
    public List<ScoreRow> listStudentsWithBase(Long classId, String semester) {
        List<User> students = userRepository.findByClassGroupIdAndRoleOrderByStudentNoAsc(classId, Role.STUDENT);
        List<ScoreRow> rows = new ArrayList<>();
        for (User student : students) {
            BigDecimal base = baseScoreRepository.findByStudentIdAndSemester(student.getId(), semester)
                    .map(BaseScore::getAcademicScore).orElse(BigDecimal.ZERO);
            rows.add(new ScoreRow(
                    student.getId(),
                    student.getStudentNo(),
                    student.getRealName(),
                    student.getClassGroup().getName(),
                    base,
                    applicationRepository.sumApprovedBonus(student.getId(), semester),
                    deductionRepository.sumDeduction(student.getId(), semester),
                    null,
                    0));
        }
        return rows;
    }

    // ---------------------------------------------------------- deductions
    public DeductionView addDeduction(User operator, DeductionRequest request) {
        User student = userRepository.findById(request.studentId())
                .orElseThrow(() -> new BusinessException("Student not found"));
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException("Deductions can only be recorded against a student");
        }
        if (request.points() == null || request.points().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Deduction points must be greater than zero");
        }
        DeductionRecord record = new DeductionRecord();
        record.setStudent(student);
        record.setCategory(request.categoryId() == null ? null
                : categoryRepository.findById(request.categoryId()).orElse(null));
        record.setPoints(request.points());
        record.setReason(request.reason() == null || request.reason().isBlank()
                ? "Disciplinary deduction" : request.reason().trim());
        record.setSemester(request.semester());
        record.setRecordedBy(operator);
        deductionRepository.save(record);
        return toDeductionView(record);
    }

    @Transactional(readOnly = true)
    public List<DeductionView> listDeductions(Long classId, String semester) {
        return deductionRepository.findByStudent_ClassGroup_IdAndSemesterOrderByCreatedAtDesc(classId, semester)
                .stream().map(this::toDeductionView).toList();
    }

    public void deleteDeduction(Long id) {
        deductionRepository.deleteById(id);
    }

    private DeductionView toDeductionView(DeductionRecord record) {
        return new DeductionView(
                record.getId(),
                record.getStudent().getId(),
                record.getStudent().getRealName(),
                record.getStudent().getStudentNo(),
                record.getCategory() == null ? null : record.getCategory().getName(),
                record.getPoints(),
                record.getReason(),
                record.getSemester(),
                record.getRecordedBy() == null ? null : record.getRecordedBy().getRealName());
    }

    // ------------------------------------------------------------- rankings
    @Transactional(readOnly = true)
    public List<ScoreRow> classRanking(Long classId, String semester) {
        return computeRows(List.of(classId), semester);
    }

    @Transactional(readOnly = true)
    public List<ScoreRow> majorRanking(Long majorId, String semester) {
        List<Long> classIds = classGroupRepository.findByMajorId(majorId).stream()
                .map(ClassGroup::getId).toList();
        return computeRows(classIds, semester);
    }

    /** The single calculation used by every ranking, export and breakdown. */
    private List<ScoreRow> computeRows(List<Long> classIds, String semester) {
        List<ScoreRow> rows = new ArrayList<>();
        for (Long classId : classIds) {
            for (User student : userRepository.findByClassGroupIdAndRoleOrderByStudentNoAsc(classId, Role.STUDENT)) {
                BigDecimal base = baseScoreRepository.findByStudentIdAndSemester(student.getId(), semester)
                        .map(BaseScore::getAcademicScore).orElse(BigDecimal.ZERO);
                BigDecimal bonus = applicationRepository.sumApprovedBonus(student.getId(), semester);
                BigDecimal deduction = deductionRepository.sumDeduction(student.getId(), semester);
                BigDecimal total = base.add(bonus).subtract(deduction);
                rows.add(new ScoreRow(
                        student.getId(),
                        student.getStudentNo(),
                        student.getRealName(),
                        student.getClassGroup() == null ? "" : student.getClassGroup().getName(),
                        base, bonus, deduction, total, 0));
            }
        }
        rows.sort(Comparator.comparing(ScoreRow::totalScore).reversed()
                .thenComparing(ScoreRow::studentNo, Comparator.nullsLast(Comparator.naturalOrder())));

        List<ScoreRow> ranked = new ArrayList<>();
        int rank = 0;
        BigDecimal previous = null;
        for (int i = 0; i < rows.size(); i++) {
            ScoreRow row = rows.get(i);
            if (previous == null || row.totalScore().compareTo(previous) != 0) {
                rank = i + 1;
                previous = row.totalScore();
            }
            ranked.add(new ScoreRow(row.studentId(), row.studentNo(), row.studentName(), row.className(),
                    row.baseScore(), row.bonusPoints(), row.deductionPoints(), row.totalScore(), rank));
        }
        return ranked;
    }

    // ------------------------------------------------------------ breakdown
    @Transactional(readOnly = true)
    public Breakdown breakdown(Long studentId, String semester) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found"));
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException("Only student accounts have an evaluation breakdown");
        }

        BigDecimal base = baseScoreRepository.findByStudentIdAndSemester(studentId, semester)
                .map(BaseScore::getAcademicScore).orElse(BigDecimal.ZERO);
        BigDecimal bonus = applicationRepository.sumApprovedBonus(studentId, semester);
        BigDecimal deduction = deductionRepository.sumDeduction(studentId, semester);
        BigDecimal total = base.add(bonus).subtract(deduction);

        List<BonusItem> bonusItems = applicationRepository.findApprovedOf(studentId, semester).stream()
                .map(app -> new BonusItem(
                        app.getCategory().getName(),
                        app.getTitle(),
                        app.getApprovedPoints() == null ? app.getRequestedPoints() : app.getApprovedPoints(),
                        DtoMapper.statusLabel(app.getStatus())))
                .toList();

        List<DeductionItem> deductionItems = deductionRepository
                .findByStudentIdAndSemesterOrderByCreatedAtDesc(studentId, semester).stream()
                .map(d -> new DeductionItem(
                        d.getCategory() == null ? "Disciplinary" : d.getCategory().getName(),
                        d.getReason(),
                        d.getPoints()))
                .toList();

        int classRank = 0;
        long classSize = 0;
        if (student.getClassGroup() != null) {
            List<ScoreRow> classRows = classRanking(student.getClassGroup().getId(), semester);
            classSize = classRows.size();
            classRank = rankOf(classRows, studentId);
        }

        int majorRank = 0;
        long majorSize = 0;
        if (student.getMajor() != null) {
            List<ScoreRow> majorRows = majorRanking(student.getMajor().getId(), semester);
            majorSize = majorRows.size();
            majorRank = rankOf(majorRows, studentId);
        }

        return new Breakdown(
                studentId,
                student.getStudentNo(),
                student.getRealName(),
                student.getClassGroup() == null ? null : student.getClassGroup().getName(),
                student.getMajor() == null ? null : student.getMajor().getName(),
                semester, base, bonus, deduction, total,
                classRank, majorRank, classSize, majorSize,
                bonusItems, deductionItems);
    }

    private int rankOf(List<ScoreRow> rows, Long studentId) {
        return rows.stream().filter(r -> r.studentId().equals(studentId))
                .map(ScoreRow::rank).findFirst().orElse(0);
    }

    // ---------------------------------------------------------------- stats
    @Transactional(readOnly = true)
    public StatsOverview stats() {
        return new StatsOverview(
                userRepository.countByRole(Role.STUDENT),
                userRepository.countByRole(Role.ADVISOR),
                userRepository.countByRole(Role.REP),
                applicationRepository.countByStatus(ApplicationStatus.PENDING_REP),
                applicationRepository.countByStatus(ApplicationStatus.REP_APPROVED),
                applicationRepository.countByStatus(ApplicationStatus.ADVISOR_APPROVED),
                applicationRepository.countByStatus(ApplicationStatus.ADVISOR_REJECTED)
                        + applicationRepository.countByStatus(ApplicationStatus.REP_REJECTED),
                classGroupRepository.count(),
                classGroupRepository.findAll().stream().map(c -> c.getMajor().getId()).distinct().count());
    }
}

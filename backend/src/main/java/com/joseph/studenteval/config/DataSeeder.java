package com.joseph.studenteval.config;

import com.joseph.studenteval.entity.*;
import com.joseph.studenteval.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Creates the demo dataset required by the README (one account per role, two classes,
 * two majors, scoring categories, base scores and applications in every workflow state).
 * Runs only when the database is empty, so restarting the backend never duplicates data.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    public static final String DEFAULT_SEMESTER = "2026-2027-1";

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final MajorRepository majorRepository;
    private final ClassGroupRepository classGroupRepository;
    private final EvaluationCategoryRepository categoryRepository;
    private final BaseScoreRepository baseScoreRepository;
    private final BonusApplicationRepository applicationRepository;
    private final DeductionRecordRepository deductionRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      MajorRepository majorRepository,
                      ClassGroupRepository classGroupRepository,
                      EvaluationCategoryRepository categoryRepository,
                      BaseScoreRepository baseScoreRepository,
                      BonusApplicationRepository applicationRepository,
                      DeductionRecordRepository deductionRepository,
                      ReviewLogRepository reviewLogRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.majorRepository = majorRepository;
        this.classGroupRepository = classGroupRepository;
        this.categoryRepository = categoryRepository;
        this.baseScoreRepository = baseScoreRepository;
        this.applicationRepository = applicationRepository;
        this.deductionRepository = deductionRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Demo data already present, skipping seeding");
            return;
        }
        log.info("Seeding demo data...");

        Major cs = major("CS", "Computer Science");
        Major se = major("SE", "Software Engineering");

        User admin = user("admin", "admin123", "System Administrator", Role.ADMIN, null, null, null);
        User advisor01 = user("advisor01", "123456", "Zhang Wei", Role.ADVISOR, null, null, cs);
        User advisor02 = user("advisor02", "123456", "Li Na", Role.ADVISOR, null, null, se);
        User rep01 = user("rep01", "123456", "Chen Yu", Role.REP, null, "2021010101", cs);
        User rep02 = user("rep02", "123456", "Wang Fang", Role.REP, null, "2021020101", se);

        ClassGroup cs2101 = group("CS2101", "2021", cs, advisor01, rep01);
        ClassGroup se2101 = group("SE2101", "2021", se, advisor02, rep02);

        rep01.setClassGroup(cs2101);
        rep02.setClassGroup(se2101);
        userRepository.saveAll(List.of(rep01, rep02));

        User stu001 = user("stu001", "123456", "Joseph Chisha", Role.STUDENT, cs2101, "2021010102", cs);
        User stu002 = user("stu002", "123456", "David Mwansa", Role.STUDENT, cs2101, "2021010103", cs);
        User stu003 = user("stu003", "123456", "Grace Banda", Role.STUDENT, cs2101, "2021010104", cs);
        User stu004 = user("stu004", "123456", "Peter Zulu", Role.STUDENT, cs2101, "2021010105", cs);
        User stu005 = user("stu005", "123456", "Mary Phiri", Role.STUDENT, cs2101, "2021010106", cs);
        User stu006 = user("stu006", "123456", "Alex Tembo", Role.STUDENT, se2101, "2021020102", se);
        User stu007 = user("stu007", "123456", "Linda Sakala", Role.STUDENT, se2101, "2021020103", se);

        EvaluationCategory civic = category("Civic & Ethical Conduct", EvaluationCategory.CategoryType.BONUS,
                "2.00", "20.00", "Volunteering, helping others, good citizenship");
        EvaluationCategory sports = category("Cultural & Sports Activities", EvaluationCategory.CategoryType.BONUS,
                "3.00", "20.00", "Sports events and cultural performances");
        EvaluationCategory volunteer = category("Volunteer Service", EvaluationCategory.CategoryType.BONUS,
                "2.00", "20.00", "Community service hours");
        EvaluationCategory competition = category("Competition Awards", EvaluationCategory.CategoryType.BONUS,
                "5.00", "30.00", "Academic or professional competitions");
        EvaluationCategory research = category("Academic Research", EvaluationCategory.CategoryType.BONUS,
                "4.00", "10.00", "Papers, patents or innovation projects");
        EvaluationCategory disciplinary = category("Disciplinary Deduction", EvaluationCategory.CategoryType.DEDUCTION,
                "5.00", "0.00", "Deduction applied by the advisor");

        base(stu001, "82.50", advisor01);
        base(stu002, "88.00", advisor01);
        base(stu003, "76.00", advisor01);
        base(stu004, "91.00", advisor01);
        base(stu005, "85.00", advisor01);
        base(stu006, "79.00", advisor02);
        base(stu007, "87.50", advisor02);

        BonusApplication approved = application(stu001, competition,
                "National Programming Contest - Second Prize",
                "Team of three, national level contest held in Hangzhou.",
                "5.00", ApplicationStatus.ADVISOR_APPROVED);
        approved.setApprovedPoints(new BigDecimal("5.00"));
        approved.setRepReviewer(rep01);
        approved.setRepReviewedAt(LocalDateTime.now().minusDays(4));
        approved.setRepComment("Evidence verified, belongs to our class.");
        approved.setAdvisorReviewer(advisor01);
        approved.setAdvisorReviewedAt(LocalDateTime.now().minusDays(3));
        approved.setAdvisorComment("Approved with 5 points");
        applicationRepository.save(approved);
        log(approved, ReviewLog.Stage.FIRST, "APPROVE", "Evidence verified, belongs to our class.", rep01);
        log(approved, ReviewLog.Stage.SECOND, "APPROVE", "Approved with 5 points", advisor01);

        BonusApplication pending = application(stu002, volunteer,
                "Community teaching volunteer - 20 hours",
                "Weekend tutoring for primary school children.",
                "2.00", ApplicationStatus.PENDING_REP);
        applicationRepository.save(pending);

        BonusApplication repApproved = application(stu003, sports,
                "University basketball tournament - team member",
                "Represented the college in the inter-college tournament.",
                "3.00", ApplicationStatus.REP_APPROVED);
        repApproved.setRepReviewer(rep01);
        repApproved.setRepReviewedAt(LocalDateTime.now().minusDays(2));
        repApproved.setRepComment("Confirmed, certificate uploaded.");
        applicationRepository.save(repApproved);
        log(repApproved, ReviewLog.Stage.FIRST, "APPROVE", "Confirmed, certificate uploaded.", rep01);

        BonusApplication returned = application(stu004, civic,
                "Volunteer work in community clean-up",
                "Participated in the campus clean-up activity.",
                "2.00", ApplicationStatus.RETURNED);
        returned.setRepReviewer(rep01);
        returned.setRepReviewedAt(LocalDateTime.now().minusDays(1));
        returned.setRepComment("Please upload the attendance certificate, the current photo is unclear.");
        applicationRepository.save(returned);
        log(returned, ReviewLog.Stage.FIRST, "RETURN",
                "Please upload the attendance certificate, the current photo is unclear.", rep01);

        BonusApplication rejected = application(stu005, competition,
                "Online coding contest participation",
                "Participated but no award certificate provided.",
                "5.00", ApplicationStatus.REP_REJECTED);
        rejected.setRepReviewer(rep01);
        rejected.setRepReviewedAt(LocalDateTime.now().minusHours(20));
        rejected.setRepComment("No award certificate, cannot be counted as a competition award.");
        applicationRepository.save(rejected);
        log(rejected, ReviewLog.Stage.FIRST, "REJECT",
                "No award certificate, cannot be counted as a competition award.", rep01);

        BonusApplication sePending = application(stu006, volunteer,
                "Library assistant volunteer",
                "30 hours of library support in the second semester.",
                "2.00", ApplicationStatus.PENDING_REP);
        applicationRepository.save(sePending);

        DeductionRecord deduction = new DeductionRecord();
        deduction.setStudent(stu002);
        deduction.setCategory(disciplinary);
        deduction.setPoints(new BigDecimal("3.00"));
        deduction.setReason("Absent from morning exercise three times");
        deduction.setSemester(DEFAULT_SEMESTER);
        deduction.setRecordedBy(advisor01);
        deductionRepository.save(deduction);

        log.info("Demo data ready: admin/admin123, advisor01|rep01|stu001 = 123456");
    }

    private void log(BonusApplication app, ReviewLog.Stage stage, String action, String comment, User reviewer) {
        ReviewLog entry = new ReviewLog();
        entry.setApplication(app);
        entry.setStage(stage);
        entry.setAction(action);
        entry.setComment(comment);
        entry.setReviewer(reviewer);
        reviewLogRepository.save(entry);
    }

    private Major major(String code, String name) {
        Major major = new Major();
        major.setCode(code);
        major.setName(name);
        return majorRepository.save(major);
    }

    private User user(String username, String rawPassword, String realName, Role role,
                      ClassGroup classGroup, String studentNo, Major major) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRealName(realName);
        user.setRole(role);
        user.setClassGroup(classGroup);
        user.setStudentNo(studentNo);
        user.setMajor(major);
        user.setEmail(username + "@taizhou.edu.cn");
        return userRepository.save(user);
    }

    private ClassGroup group(String name, String grade, Major major, User advisor, User representative) {
        ClassGroup group = new ClassGroup();
        group.setName(name);
        group.setGrade(grade);
        group.setMajor(major);
        group.setAdvisor(advisor);
        group.setRepresentative(representative);
        return classGroupRepository.save(group);
    }

    private EvaluationCategory category(String name, EvaluationCategory.CategoryType type,
                                        String defaultPoints, String weight, String description) {
        EvaluationCategory category = new EvaluationCategory();
        category.setName(name);
        category.setType(type);
        category.setDefaultPoints(new BigDecimal(defaultPoints));
        category.setWeight(new BigDecimal(weight));
        category.setDescription(description);
        category.setActive(true);
        return categoryRepository.save(category);
    }

    private void base(User student, String score, User enteredBy) {
        BaseScore baseScore = new BaseScore();
        baseScore.setStudent(student);
        baseScore.setSemester(DEFAULT_SEMESTER);
        baseScore.setAcademicScore(new BigDecimal(score));
        baseScore.setEnteredBy(enteredBy);
        baseScoreRepository.save(baseScore);
    }

    private BonusApplication application(User student, EvaluationCategory category, String title,
                                         String description, String requestedPoints,
                                         ApplicationStatus status) {
        BonusApplication app = new BonusApplication();
        app.setStudent(student);
        app.setCategory(category);
        app.setTitle(title);
        app.setDescription(description);
        app.setRequestedPoints(new BigDecimal(requestedPoints));
        app.setSemester(DEFAULT_SEMESTER);
        app.setStatus(status);
        return app;
    }
}

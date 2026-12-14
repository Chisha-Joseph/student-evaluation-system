package com.joseph.studenteval.service;

import com.joseph.studenteval.dto.OrgDtos.*;
import com.joseph.studenteval.entity.ClassGroup;
import com.joseph.studenteval.entity.EvaluationCategory;
import com.joseph.studenteval.entity.Major;
import com.joseph.studenteval.entity.Role;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.exception.BusinessException;
import com.joseph.studenteval.mapper.DtoMapper;
import com.joseph.studenteval.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Administrator functions: majors, classes, accounts and scoring categories.
 */
@Service
@Transactional
public class OrgService {

    private final MajorRepository majorRepository;
    private final ClassGroupRepository classGroupRepository;
    private final UserRepository userRepository;
    private final EvaluationCategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    public OrgService(MajorRepository majorRepository,
                      ClassGroupRepository classGroupRepository,
                      UserRepository userRepository,
                      EvaluationCategoryRepository categoryRepository,
                      PasswordEncoder passwordEncoder) {
        this.majorRepository = majorRepository;
        this.classGroupRepository = classGroupRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ---------------------------------------------------------------- majors
    @Transactional(readOnly = true)
    public List<MajorView> listMajors() {
        return majorRepository.findAll().stream()
                .sorted(Comparator.comparing(Major::getCode))
                .map(m -> DtoMapper.toMajorView(m, classGroupRepository.findByMajorId(m.getId()).size()))
                .toList();
    }

    public MajorView createMajor(MajorRequest request) {
        if (request.code() == null || request.code().isBlank()
                || request.name() == null || request.name().isBlank()) {
            throw new BusinessException("Major code and name are required");
        }
        if (majorRepository.existsByCode(request.code().trim())) {
            throw new BusinessException("This major code already exists");
        }
        Major major = new Major();
        major.setCode(request.code().trim());
        major.setName(request.name().trim());
        majorRepository.save(major);
        return DtoMapper.toMajorView(major, 0);
    }

    public MajorView updateMajor(Long id, MajorRequest request) {
        Major major = majorRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Major not found"));
        if (!major.getCode().equals(request.code()) && majorRepository.existsByCode(request.code().trim())) {
            throw new BusinessException("This major code already exists");
        }
        major.setCode(request.code().trim());
        major.setName(request.name().trim());
        return DtoMapper.toMajorView(major, classGroupRepository.findByMajorId(id).size());
    }

    public void deleteMajor(Long id) {
        if (!classGroupRepository.findByMajorId(id).isEmpty()) {
            throw new BusinessException("This major still has classes, remove them first");
        }
        majorRepository.deleteById(id);
    }

    // --------------------------------------------------------------- classes
    @Transactional(readOnly = true)
    public List<ClassView> listClasses() {
        return classGroupRepository.findAll().stream()
                .sorted(Comparator.comparing(ClassGroup::getName))
                .map(this::toClassView)
                .toList();
    }

    private ClassView toClassView(ClassGroup group) {
        long students = userRepository.findByClassGroupIdAndRoleOrderByStudentNoAsc(group.getId(), Role.STUDENT).size();
        return DtoMapper.toClassView(group, students);
    }

    public ClassView createClass(ClassRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("Class name is required");
        }
        ClassGroup group = new ClassGroup();
        applyClassRequest(group, request);
        classGroupRepository.save(group);
        return toClassView(group);
    }

    public ClassView updateClass(Long id, ClassRequest request) {
        ClassGroup group = classGroupRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Class not found"));
        applyClassRequest(group, request);
        return toClassView(group);
    }

    private void applyClassRequest(ClassGroup group, ClassRequest request) {
        group.setName(request.name().trim());
        group.setGrade(request.grade());
        group.setMajor(majorRepository.findById(request.majorId())
                .orElseThrow(() -> new BusinessException("The selected major does not exist")));

        group.setAdvisor(request.advisorId() == null ? null : requireUser(request.advisorId(), Role.ADVISOR));
        group.setRepresentative(request.representativeId() == null
                ? null
                : requireUser(request.representativeId(), Role.REP));
    }

    public void deleteClass(Long id) {
        long students = userRepository.findByClassGroupIdAndRoleOrderByStudentNoAsc(id, Role.STUDENT).size();
        if (students > 0) {
            throw new BusinessException("This class still has " + students + " student(s), move them first");
        }
        classGroupRepository.deleteById(id);
    }

    private User requireUser(Long id, Role expected) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("User not found"));
        if (user.getRole() != expected) {
            throw new BusinessException("Selected user does not have the " + expected + " role");
        }
        return user;
    }

    // ----------------------------------------------------------------- users
    @Transactional(readOnly = true)
    public List<UserView> listUsers(Role role, Long classId, String keyword) {
        return userRepository.findAll().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> classId == null || (u.getClassGroup() != null && u.getClassGroup().getId().equals(classId)))
                .filter(u -> keyword == null || keyword.isBlank()
                        || u.getUsername().toLowerCase().contains(keyword.toLowerCase())
                        || u.getRealName().toLowerCase().contains(keyword.toLowerCase())
                        || (u.getStudentNo() != null && u.getStudentNo().contains(keyword)))
                .sorted(Comparator.comparing(User::getRole).thenComparing(User::getId))
                .map(DtoMapper::toUserView)
                .toList();
    }

    public UserView createUser(UserRequest request) {
        if (request.username() == null || request.username().isBlank()) {
            throw new BusinessException("Username is required");
        }
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new BusinessException("This username is already taken");
        }
        if (request.password() == null || request.password().length() < 6) {
            throw new BusinessException("Initial password must be at least 6 characters");
        }
        if (request.role() == null) {
            throw new BusinessException("Role is required");
        }
        User user = new User();
        user.setUsername(request.username().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        applyUserRequest(user, request);
        userRepository.save(user);
        return DtoMapper.toUserView(user);
    }

    public UserView updateUser(Long id, UserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("User not found"));
        if (request.password() != null && !request.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        applyUserRequest(user, request);
        return DtoMapper.toUserView(user);
    }

    private void applyUserRequest(User user, UserRequest request) {
        user.setRealName(request.realName() == null ? user.getUsername() : request.realName().trim());
        user.setRole(request.role() == null ? user.getRole() : request.role());
        user.setStudentNo(request.studentNo());
        user.setEmail(request.email());
        user.setEnabled(request.enabled() == null || request.enabled());

        if (request.majorId() != null) {
            user.setMajor(majorRepository.findById(request.majorId())
                    .orElseThrow(() -> new BusinessException("The selected major does not exist")));
        } else {
            user.setMajor(null);
        }

        if (request.classId() != null) {
            ClassGroup group = classGroupRepository.findById(request.classId())
                    .orElseThrow(() -> new BusinessException("The selected class does not exist"));
            user.setClassGroup(group);
            if (user.getMajor() == null) {
                user.setMajor(group.getMajor());
            }
        } else {
            user.setClassGroup(null);
        }

        if (user.getRole() == Role.STUDENT && user.getClassGroup() == null) {
            throw new BusinessException("A student account must belong to a class");
        }
    }

    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("User not found"));
        if (user.getRole() == Role.ADMIN && userRepository.countByRole(Role.ADMIN) <= 1) {
            throw new BusinessException("The last administrator account cannot be deleted");
        }
        userRepository.delete(user);
    }

    // ------------------------------------------------------------ categories
    @Transactional(readOnly = true)
    public List<CategoryView> listCategories() {
        return categoryRepository.findAll().stream()
                .sorted(Comparator.comparing(EvaluationCategory::getId))
                .map(DtoMapper::toCategoryView)
                .toList();
    }

    public CategoryView createCategory(CategoryRequest request) {
        EvaluationCategory category = new EvaluationCategory();
        applyCategoryRequest(category, request);
        categoryRepository.save(category);
        return DtoMapper.toCategoryView(category);
    }

    public CategoryView updateCategory(Long id, CategoryRequest request) {
        EvaluationCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Category not found"));
        applyCategoryRequest(category, request);
        return DtoMapper.toCategoryView(category);
    }

    private void applyCategoryRequest(EvaluationCategory category, CategoryRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("Category name is required");
        }
        category.setName(request.name().trim());
        category.setType("DEDUCTION".equalsIgnoreCase(request.type())
                ? EvaluationCategory.CategoryType.DEDUCTION
                : EvaluationCategory.CategoryType.BONUS);
        category.setDefaultPoints(request.defaultPoints() == null ? BigDecimal.ZERO : request.defaultPoints());
        category.setWeight(request.weight() == null ? BigDecimal.ZERO : request.weight());
        category.setDescription(request.description());
        category.setActive(request.active() == null || request.active());
    }

    public void deleteCategory(Long id) {
        categoryRepository.deleteById(id);
    }
}

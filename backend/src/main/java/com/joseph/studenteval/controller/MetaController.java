package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.OrgDtos.CategoryView;
import com.joseph.studenteval.dto.OrgDtos.ClassView;
import com.joseph.studenteval.dto.OrgDtos.MajorView;
import com.joseph.studenteval.dto.OrgDtos.UserView;
import com.joseph.studenteval.entity.ClassGroup;
import com.joseph.studenteval.entity.Role;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.mapper.DtoMapper;
import com.joseph.studenteval.repository.ClassGroupRepository;
import com.joseph.studenteval.repository.EvaluationCategoryRepository;
import com.joseph.studenteval.repository.MajorRepository;
import com.joseph.studenteval.repository.UserRepository;
import com.joseph.studenteval.service.ScopeService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only reference data used to populate dropdowns and filters.
 */
@RestController
@RequestMapping("/api/meta")
public class MetaController {

    private final ClassGroupRepository classGroupRepository;
    private final MajorRepository majorRepository;
    private final EvaluationCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ScopeService scopeService;

    public MetaController(ClassGroupRepository classGroupRepository,
                          MajorRepository majorRepository,
                          EvaluationCategoryRepository categoryRepository,
                          UserRepository userRepository,
                          ScopeService scopeService) {
        this.classGroupRepository = classGroupRepository;
        this.majorRepository = majorRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.scopeService = scopeService;
    }

    @GetMapping("/classes")
    public List<ClassView> classes() {
        return classGroupRepository.findAll().stream()
                .map(c -> DtoMapper.toClassView(c,
                        userRepository.findByClassGroupIdAndRoleOrderByStudentNoAsc(c.getId(), Role.STUDENT).size()))
                .toList();
    }

    /** The classes the logged-in user is allowed to work on. */
    @GetMapping("/my-classes")
    public List<ClassView> myClasses(@AuthenticationPrincipal User user) {
        List<Long> ids = scopeService.visibleClassIds(user);
        List<ClassGroup> groups = user.getRole() == Role.ADMIN
                ? classGroupRepository.findAll()
                : classGroupRepository.findAllById(ids);
        return groups.stream()
                .map(c -> DtoMapper.toClassView(c,
                        userRepository.findByClassGroupIdAndRoleOrderByStudentNoAsc(c.getId(), Role.STUDENT).size()))
                .toList();
    }

    @GetMapping("/majors")
    public List<MajorView> majors() {
        return majorRepository.findAll().stream()
                .map(m -> DtoMapper.toMajorView(m, classGroupRepository.findByMajorId(m.getId()).size()))
                .toList();
    }

    @GetMapping("/categories")
    public List<CategoryView> activeCategories() {
        return categoryRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(DtoMapper::toCategoryView)
                .toList();
    }

    @GetMapping("/advisors")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserView> advisors() {
        return userRepository.findByRoleOrderByRealNameAsc(Role.ADVISOR).stream()
                .map(DtoMapper::toUserView).toList();
    }

    @GetMapping("/representatives")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserView> representatives() {
        return userRepository.findByRoleOrderByRealNameAsc(Role.REP).stream()
                .map(DtoMapper::toUserView).toList();
    }
}

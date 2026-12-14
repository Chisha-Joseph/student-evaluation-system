package com.joseph.studenteval.service;

import com.joseph.studenteval.entity.ClassGroup;
import com.joseph.studenteval.entity.Role;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.repository.ClassGroupRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Resolves "which classes may this user act on", the core of data isolation.
 */
@Service
public class ScopeService {

    private final ClassGroupRepository classGroupRepository;

    public ScopeService(ClassGroupRepository classGroupRepository) {
        this.classGroupRepository = classGroupRepository;
    }

    public List<Long> advisorClassIds(User advisor) {
        return classGroupRepository.findByAdvisorId(advisor.getId()).stream()
                .map(ClassGroup::getId)
                .toList();
    }

    public List<Long> representativeClassIds(User rep) {
        return classGroupRepository.findByRepresentativeId(rep.getId()).stream()
                .map(ClassGroup::getId)
                .toList();
    }

    /** The single class a representative owns; null when the account is not linked. */
    public ClassGroup representativeClass(User rep) {
        List<ClassGroup> groups = classGroupRepository.findByRepresentativeId(rep.getId());
        return groups.isEmpty() ? null : groups.get(0);
    }

    /**
     * Class ids whose data the user is allowed to see: admin sees everything,
     * advisor sees assigned classes, representative sees their own class,
     * student sees their own class.
     */
    public List<Long> visibleClassIds(User user) {
        return switch (user.getRole()) {
            case ADMIN -> classGroupRepository.findAll().stream().map(ClassGroup::getId).toList();
            case ADVISOR -> advisorClassIds(user);
            case REP -> representativeClassIds(user);
            case STUDENT -> user.getClassGroup() == null
                    ? List.of()
                    : List.of(user.getClassGroup().getId());
        };
    }

    public void requireClassVisible(User user, Long classGroupId) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (!visibleClassIds(user).contains(classGroupId)) {
            throw new IllegalArgumentException("You are not allowed to access this class");
        }
    }
}

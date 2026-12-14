package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.Role;
import com.joseph.studenteval.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    /**
     * Used by the JWT filter: the security context keeps this entity for the whole
     * request, so the class/major graph must already be initialised before the
     * filter's transaction ends.
     */
    @EntityGraph(attributePaths = {"classGroup", "major", "classGroup.major",
            "classGroup.advisor", "classGroup.representative"})
    Optional<User> findWithScopeByUsername(String username);

    boolean existsByUsername(String username);

    List<User> findByRoleOrderByRealNameAsc(Role role);

    List<User> findByClassGroupIdAndRoleOrderByStudentNoAsc(Long classGroupId, Role role);

    long countByRole(Role role);
}

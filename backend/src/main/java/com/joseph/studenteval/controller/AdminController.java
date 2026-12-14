package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.OrgDtos.*;
import com.joseph.studenteval.service.OrgService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Administrative maintenance of majors, classes, accounts and categories.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final OrgService orgService;

    public AdminController(OrgService orgService) {
        this.orgService = orgService;
    }

    // ---------------------------------------------------------------- majors
    @GetMapping("/majors")
    public List<MajorView> majors() {
        return orgService.listMajors();
    }

    @PostMapping("/majors")
    public MajorView createMajor(@RequestBody MajorRequest request) {
        return orgService.createMajor(request);
    }

    @PutMapping("/majors/{id}")
    public MajorView updateMajor(@PathVariable Long id, @RequestBody MajorRequest request) {
        return orgService.updateMajor(id, request);
    }

    @DeleteMapping("/majors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMajor(@PathVariable Long id) {
        orgService.deleteMajor(id);
    }

    // --------------------------------------------------------------- classes
    @GetMapping("/classes")
    public List<ClassView> classes() {
        return orgService.listClasses();
    }

    @PostMapping("/classes")
    public ClassView createClass(@RequestBody ClassRequest request) {
        return orgService.createClass(request);
    }

    @PutMapping("/classes/{id}")
    public ClassView updateClass(@PathVariable Long id, @RequestBody ClassRequest request) {
        return orgService.updateClass(id, request);
    }

    @DeleteMapping("/classes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClass(@PathVariable Long id) {
        orgService.deleteClass(id);
    }

    // ----------------------------------------------------------------- users
    @GetMapping("/users")
    public List<UserView> users(@RequestParam(required = false) String role,
                                @RequestParam(required = false) Long classId,
                                @RequestParam(required = false) String keyword) {
        var roleFilter = role == null || role.isBlank()
                ? null : com.joseph.studenteval.entity.Role.valueOf(role.toUpperCase());
        return orgService.listUsers(roleFilter, classId, keyword);
    }

    @PostMapping("/users")
    public UserView createUser(@RequestBody UserRequest request) {
        return orgService.createUser(request);
    }

    @PutMapping("/users/{id}")
    public UserView updateUser(@PathVariable Long id, @RequestBody UserRequest request) {
        return orgService.updateUser(id, request);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id) {
        orgService.deleteUser(id);
    }

    // ------------------------------------------------------------ categories
    @GetMapping("/categories")
    public List<CategoryView> categories() {
        return orgService.listCategories();
    }

    @PostMapping("/categories")
    public CategoryView createCategory(@RequestBody CategoryRequest request) {
        return orgService.createCategory(request);
    }

    @PutMapping("/categories/{id}")
    public CategoryView updateCategory(@PathVariable Long id, @RequestBody CategoryRequest request) {
        return orgService.updateCategory(id, request);
    }

    @DeleteMapping("/categories/{id}")
    public Map<String, String> deleteCategory(@PathVariable Long id) {
        orgService.deleteCategory(id);
        return Map.of("message", "Category deleted");
    }
}

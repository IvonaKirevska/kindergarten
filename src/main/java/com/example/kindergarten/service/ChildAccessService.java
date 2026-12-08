package com.example.kindergarten.service;

import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.domain.Child;
import com.example.kindergarten.domain.TeacherClass;
import com.example.kindergarten.repository.AppUserRepository;
import com.example.kindergarten.repository.ChildRepository;
import com.example.kindergarten.repository.ParentChildRepository;
import com.example.kindergarten.repository.TeacherClassRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class ChildAccessService {
    private final AppUserRepository users;
    private final ChildRepository children;
    private final TeacherClassRepository teacherClasses;
    private final ParentChildRepository parentChildren;

    public ChildAccessService(
            AppUserRepository users,
            ChildRepository children,
            TeacherClassRepository teacherClasses,
            ParentChildRepository parentChildren) {
        this.users = users;
        this.children = children;
        this.teacherClasses = teacherClasses;
        this.parentChildren = parentChildren;
    }

    public AppUser requireUser(UUID userId) {
        return users.findById(userId)
                .filter(user -> user.getStatus() == AppUser.Status.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public Child requireReadableChild(UUID userId, UUID childId) {
        AppUser user = requireUser(userId);
        Child child = children.findByIdAndKindergarten_Id(childId, user.getKindergarten().getId())
                .orElseThrow(() -> notFound());
        if (user.getRole() == AppUser.Role.ADMIN) {
            return child;
        }
        if (user.getRole() == AppUser.Role.TEACHER
                && child.getClassGroup() != null
                && child.getClassGroup().getKindergarten().getId().equals(user.getKindergarten().getId())
                && teacherClasses.existsByTeacher_IdAndClassGroup_Id(userId, child.getClassGroup().getId())) {
            return child;
        }
        if (user.getRole() == AppUser.Role.PARENT
                && parentChildren.existsByParent_IdAndChild_Id(userId, childId)) {
            return child;
        }
        throw notFound();
    }

    public Child requireWritableChild(UUID userId, UUID childId) {
        AppUser user = requireUser(userId);
        Child child = children.findByIdAndKindergarten_Id(childId, user.getKindergarten().getId())
                .orElseThrow(() -> notFound());
        if (user.getRole() == AppUser.Role.ADMIN) {
            return child;
        }
        if (user.getRole() == AppUser.Role.TEACHER
                && child.getClassGroup() != null
                && child.getClassGroup().getKindergarten().getId().equals(user.getKindergarten().getId())
                && teacherClasses.existsByTeacher_IdAndClassGroup_Id(userId, child.getClassGroup().getId())) {
            return child;
        }
        throw notFound();
    }

    public void requireTeacherAssigned(AppUser user, UUID classGroupId) {
        if (user.getRole() != AppUser.Role.TEACHER
                || !teacherClasses.existsByTeacher_IdAndClassGroup_Id(user.getId(), classGroupId)) {
            throw notFound();
        }
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Child not found");
    }
}

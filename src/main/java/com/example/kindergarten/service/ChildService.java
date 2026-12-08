package com.example.kindergarten.service;

import com.example.kindergarten.api.dto.ChildDtos;
import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.domain.Child;
import com.example.kindergarten.domain.ClassGroup;
import com.example.kindergarten.domain.ParentChild;
import com.example.kindergarten.domain.TeacherClass;
import com.example.kindergarten.repository.ChildRepository;
import com.example.kindergarten.repository.ClassGroupRepository;
import com.example.kindergarten.repository.ParentChildRepository;
import com.example.kindergarten.repository.TeacherClassRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class ChildService {
    private final ChildAccessService childAccess;
    private final ChildRepository children;
    private final ClassGroupRepository classGroups;
    private final TeacherClassRepository teacherClasses;
    private final ParentChildRepository parentChildren;

    public ChildService(
            ChildAccessService childAccess,
            ChildRepository children,
            ClassGroupRepository classGroups,
            TeacherClassRepository teacherClasses,
            ParentChildRepository parentChildren) {
        this.childAccess = childAccess;
        this.children = children;
        this.classGroups = classGroups;
        this.teacherClasses = teacherClasses;
        this.parentChildren = parentChildren;
    }

    @Transactional(readOnly = true)
    public List<ChildDtos.Response> list(UUID userId) {
        AppUser user = childAccess.requireUser(userId);
        List<Child> visibleChildren;
        if (user.getRole() == AppUser.Role.ADMIN) {
            visibleChildren = children.findByKindergarten_IdOrderByLastNameAscFirstNameAsc(
                    user.getKindergarten().getId());
        } else if (user.getRole() == AppUser.Role.TEACHER) {
            List<UUID> classIds = teacherClasses.findByTeacher_Id(userId).stream()
                    .map(TeacherClass::getClassGroup)
                    .filter(group -> group.getKindergarten().getId().equals(user.getKindergarten().getId()))
                    .map(ClassGroup::getId)
                    .toList();
            visibleChildren = classIds.isEmpty()
                    ? List.of()
                    : children.findByKindergarten_IdAndClassGroup_IdInOrderByLastNameAscFirstNameAsc(
                            user.getKindergarten().getId(), classIds);
        } else {
            List<UUID> childIds = parentChildren.findByParent_Id(userId).stream()
                    .map(ParentChild::getChild)
                    .filter(child -> child.getKindergarten().getId().equals(user.getKindergarten().getId()))
                    .map(Child::getId)
                    .toList();
            visibleChildren = childIds.isEmpty()
                    ? List.of()
                    : children.findByIdInOrderByLastNameAscFirstNameAsc(childIds);
        }
        return visibleChildren.stream().map(this::toResponse).toList();
    }

    @Transactional
    public ChildDtos.Response create(UUID userId, ChildDtos.CreateRequest request) {
        AppUser user = childAccess.requireUser(userId);
        if (user.getRole() != AppUser.Role.ADMIN && user.getRole() != AppUser.Role.TEACHER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        ClassGroup classGroup = null;
        if (request.classGroupId() != null) {
            classGroup = classGroups.findByIdAndKindergarten_Id(
                            request.classGroupId(), user.getKindergarten().getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class group not found"));
            if (user.getRole() == AppUser.Role.TEACHER) {
                childAccess.requireTeacherAssigned(user, classGroup.getId());
            }
        } else if (user.getRole() == AppUser.Role.TEACHER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Teachers must assign a class group");
        }

        Child child = new Child(user.getKindergarten(), request.firstName().trim(), request.lastName().trim());
        child.setBirthDate(request.birthDate());
        child.setPhotoConsent(request.photoConsent());
        child.setClassGroup(classGroup);
        return toResponse(children.save(child));
    }

    @Transactional
    public ChildDtos.Response update(UUID userId, UUID childId, ChildDtos.UpdateRequest request) {
        Child child = childAccess.requireWritableChild(userId, childId);
        child.setFirstName(request.firstName().trim());
        child.setLastName(request.lastName().trim());
        child.setBirthDate(request.birthDate());
        child.setPhotoConsent(request.photoConsent());
        child.setLeftAt(request.leftAt());
        return toResponse(child);
    }

    private ChildDtos.Response toResponse(Child child) {
        ClassGroup group = child.getClassGroup();
        return new ChildDtos.Response(child.getId(), child.getFirstName(), child.getLastName(),
                child.getBirthDate(), child.isPhotoConsent(),
                group == null ? null : group.getId(),
                group == null ? null : group.getName(),
                child.getLeftAt());
    }
}

package com.example.kindergarten.domain;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "teacher_class")
public class TeacherClass {
    @EmbeddedId
    private TeacherClassId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("teacherId")
    @JoinColumn(name = "teacher_id", nullable = false)
    private AppUser teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("classGroupId")
    @JoinColumn(name = "class_group_id", nullable = false)
    private ClassGroup classGroup;

    protected TeacherClass() {
    }

    public TeacherClass(AppUser teacher, ClassGroup classGroup) {
        this.teacher = teacher;
        this.classGroup = classGroup;
    }

    public TeacherClassId getId() {
        return id;
    }

    public AppUser getTeacher() {
        return teacher;
    }

    public ClassGroup getClassGroup() {
        return classGroup;
    }
}

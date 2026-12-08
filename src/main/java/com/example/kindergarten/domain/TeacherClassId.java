package com.example.kindergarten.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class TeacherClassId implements Serializable {
    @Column(name = "teacher_id")
    private UUID teacherId;

    @Column(name = "class_group_id")
    private UUID classGroupId;

    protected TeacherClassId() {
    }

    public TeacherClassId(UUID teacherId, UUID classGroupId) {
        this.teacherId = teacherId;
        this.classGroupId = classGroupId;
    }

    public UUID getTeacherId() {
        return teacherId;
    }

    public UUID getClassGroupId() {
        return classGroupId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TeacherClassId that)) {
            return false;
        }
        return Objects.equals(teacherId, that.teacherId)
                && Objects.equals(classGroupId, that.classGroupId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(teacherId, classGroupId);
    }
}

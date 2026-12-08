package com.example.kindergarten.repository;

import com.example.kindergarten.domain.TeacherClass;
import com.example.kindergarten.domain.TeacherClassId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeacherClassRepository extends JpaRepository<TeacherClass, TeacherClassId> {
    List<TeacherClass> findByTeacher_Id(UUID teacherId);

    boolean existsByTeacher_IdAndClassGroup_Id(UUID teacherId, UUID classGroupId);
}

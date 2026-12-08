package com.example.kindergarten.repository;

import com.example.kindergarten.domain.ClassGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ClassGroupRepository extends JpaRepository<ClassGroup, UUID> {
    Optional<ClassGroup> findByIdAndKindergarten_Id(UUID id, UUID kindergartenId);
}

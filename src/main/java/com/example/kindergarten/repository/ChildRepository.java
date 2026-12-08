package com.example.kindergarten.repository;

import com.example.kindergarten.domain.Child;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChildRepository extends JpaRepository<Child, UUID> {
    List<Child> findByKindergarten_IdOrderByLastNameAscFirstNameAsc(UUID kindergartenId);

    List<Child> findByClassGroup_IdInOrderByLastNameAscFirstNameAsc(List<UUID> classGroupIds);

    List<Child> findByKindergarten_IdAndClassGroup_IdInOrderByLastNameAscFirstNameAsc(
            UUID kindergartenId, List<UUID> classGroupIds);

    List<Child> findByIdInOrderByLastNameAscFirstNameAsc(List<UUID> childIds);

    Optional<Child> findByIdAndKindergarten_Id(UUID id, UUID kindergartenId);
}

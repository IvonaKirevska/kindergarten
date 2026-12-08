package com.example.kindergarten.repository;

import com.example.kindergarten.domain.ParentChild;
import com.example.kindergarten.domain.ParentChildId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ParentChildRepository extends JpaRepository<ParentChild, ParentChildId> {
    List<ParentChild> findByParent_Id(UUID parentId);

    boolean existsByParent_IdAndChild_Id(UUID parentId, UUID childId);
}

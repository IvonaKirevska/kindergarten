package com.example.kindergarten.repository;

import com.example.kindergarten.domain.MealEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MealEntryRepository extends JpaRepository<MealEntry, UUID> {
    List<MealEntry> findByChild_IdOrderByEatenAtDesc(UUID childId);
}

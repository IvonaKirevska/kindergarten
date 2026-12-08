package com.example.kindergarten.repository;

import com.example.kindergarten.domain.SleepEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SleepEntryRepository extends JpaRepository<SleepEntry, UUID> {
    List<SleepEntry> findByChild_IdOrderByStartTimeDesc(UUID childId);

    Optional<SleepEntry> findByIdAndChild_Id(UUID id, UUID childId);

    boolean existsByChild_IdAndEndTimeIsNull(UUID childId);
}

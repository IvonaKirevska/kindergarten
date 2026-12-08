package com.example.kindergarten.repository;

import com.example.kindergarten.domain.DailyNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DailyNoteRepository extends JpaRepository<DailyNote, UUID> {
    List<DailyNote> findByChild_IdOrderByNoteDateDesc(UUID childId);
}

package com.example.kindergarten.service;

import com.example.kindergarten.api.dto.CareDtos;
import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.domain.Child;
import com.example.kindergarten.domain.DailyNote;
import com.example.kindergarten.domain.MealEntry;
import com.example.kindergarten.domain.SleepEntry;
import com.example.kindergarten.repository.AppUserRepository;
import com.example.kindergarten.repository.DailyNoteRepository;
import com.example.kindergarten.repository.MealEntryRepository;
import com.example.kindergarten.repository.SleepEntryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class DailyCareService {
    private final ChildAccessService childAccess;
    private final AppUserRepository users;
    private final MealEntryRepository meals;
    private final SleepEntryRepository sleepEntries;
    private final DailyNoteRepository dailyNotes;

    public DailyCareService(
            ChildAccessService childAccess,
            AppUserRepository users,
            MealEntryRepository meals,
            SleepEntryRepository sleepEntries,
            DailyNoteRepository dailyNotes) {
        this.childAccess = childAccess;
        this.users = users;
        this.meals = meals;
        this.sleepEntries = sleepEntries;
        this.dailyNotes = dailyNotes;
    }

    @Transactional(readOnly = true)
    public List<CareDtos.MealResponse> listMeals(UUID userId, UUID childId) {
        childAccess.requireReadableChild(userId, childId);
        return meals.findByChild_IdOrderByEatenAtDesc(childId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public CareDtos.MealResponse addMeal(UUID userId, UUID childId, CareDtos.MealRequest request) {
        Child child = childAccess.requireWritableChild(userId, childId);
        AppUser creator = users.getReferenceById(userId);
        MealEntry entry = new MealEntry(child.getKindergarten(), child, request.eatenAt(),
                request.mealType(), request.amountEaten());
        entry.setNote(request.note());
        entry.setCreatedBy(creator);
        return toResponse(meals.save(entry));
    }

    @Transactional(readOnly = true)
    public List<CareDtos.SleepResponse> listSleep(UUID userId, UUID childId) {
        childAccess.requireReadableChild(userId, childId);
        return sleepEntries.findByChild_IdOrderByStartTimeDesc(childId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public CareDtos.SleepResponse startSleep(UUID userId, UUID childId, CareDtos.SleepRequest request) {
        Child child = childAccess.requireWritableChild(userId, childId);
        if (sleepEntries.existsByChild_IdAndEndTimeIsNull(childId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Child already has an open sleep entry");
        }
        SleepEntry entry = new SleepEntry(child.getKindergarten(), child, request.startTime());
        entry.setNote(request.note());
        entry.setCreatedBy(users.getReferenceById(userId));
        try {
            return toResponse(sleepEntries.saveAndFlush(entry));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Child already has an open sleep entry", exception);
        }
    }

    @Transactional
    public CareDtos.SleepResponse endSleep(
            UUID userId, UUID childId, UUID sleepEntryId, CareDtos.EndSleepRequest request) {
        childAccess.requireWritableChild(userId, childId);
        SleepEntry entry = sleepEntries.findByIdAndChild_Id(sleepEntryId, childId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sleep entry not found"));
        if (entry.getEndTime() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sleep entry has already ended");
        }
        if (!request.endTime().isAfter(entry.getStartTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        entry.setEndTime(request.endTime());
        return toResponse(entry);
    }

    @Transactional(readOnly = true)
    public List<CareDtos.DailyNoteResponse> listDailyNotes(UUID userId, UUID childId) {
        childAccess.requireReadableChild(userId, childId);
        return dailyNotes.findByChild_IdOrderByNoteDateDesc(childId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public CareDtos.DailyNoteResponse addDailyNote(
            UUID userId, UUID childId, CareDtos.DailyNoteRequest request) {
        Child child = childAccess.requireWritableChild(userId, childId);
        DailyNote note = new DailyNote(child.getKindergarten(), child, request.noteDate());
        note.setMood(request.mood());
        note.setText(request.text());
        note.setCreatedBy(users.getReferenceById(userId));
        return toResponse(dailyNotes.save(note));
    }

    private CareDtos.MealResponse toResponse(MealEntry entry) {
        return new CareDtos.MealResponse(entry.getId(), entry.getEatenAt(), entry.getMealType(),
                entry.getAmountEaten(), entry.getNote(),
                entry.getCreatedBy() == null ? null : entry.getCreatedBy().getId());
    }

    private CareDtos.SleepResponse toResponse(SleepEntry entry) {
        return new CareDtos.SleepResponse(entry.getId(), entry.getStartTime(), entry.getEndTime(),
                entry.getNote(), entry.getCreatedBy() == null ? null : entry.getCreatedBy().getId());
    }

    private CareDtos.DailyNoteResponse toResponse(DailyNote note) {
        return new CareDtos.DailyNoteResponse(note.getId(), note.getNoteDate(), note.getMood(),
                note.getText(), note.getCreatedBy() == null ? null : note.getCreatedBy().getId());
    }
}

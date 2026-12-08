package com.example.kindergarten.api.dto;

import com.example.kindergarten.domain.DailyNote;
import com.example.kindergarten.domain.MealEntry;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class CareDtos {
    private CareDtos() {
    }

    public record MealRequest(
            @NotNull Instant eatenAt,
            @NotNull MealEntry.MealType mealType,
            @NotNull MealEntry.AmountEaten amountEaten,
            @Size(max = 2000) String note) {
    }

    public record MealResponse(
            UUID id,
            Instant eatenAt,
            MealEntry.MealType mealType,
            MealEntry.AmountEaten amountEaten,
            String note,
            UUID createdBy) {
    }

    public record SleepRequest(@NotNull Instant startTime, @Size(max = 2000) String note) {
    }

    public record EndSleepRequest(@NotNull Instant endTime) {
    }

    public record SleepResponse(
            UUID id,
            Instant startTime,
            Instant endTime,
            String note,
            UUID createdBy) {
    }

    public record DailyNoteRequest(
            @NotNull LocalDate noteDate,
            DailyNote.Mood mood,
            @Size(max = 5000) String text) {
    }

    public record DailyNoteResponse(
            UUID id,
            LocalDate noteDate,
            DailyNote.Mood mood,
            String text,
            UUID createdBy) {
    }
}

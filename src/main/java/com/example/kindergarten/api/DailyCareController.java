package com.example.kindergarten.api;

import com.example.kindergarten.api.dto.CareDtos;
import com.example.kindergarten.service.DailyCareService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/children/{childId}")
public class DailyCareController {
    private final DailyCareService dailyCareService;

    public DailyCareController(DailyCareService dailyCareService) {
        this.dailyCareService = dailyCareService;
    }

    @GetMapping("/meals")
    public List<CareDtos.MealResponse> listMeals(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID childId) {
        return dailyCareService.listMeals(userId(jwt), childId);
    }

    @PostMapping("/meals")
    @ResponseStatus(HttpStatus.CREATED)
    public CareDtos.MealResponse addMeal(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID childId,
            @Valid @RequestBody CareDtos.MealRequest request) {
        return dailyCareService.addMeal(userId(jwt), childId, request);
    }

    @GetMapping("/sleep")
    public List<CareDtos.SleepResponse> listSleep(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID childId) {
        return dailyCareService.listSleep(userId(jwt), childId);
    }

    @PostMapping("/sleep")
    @ResponseStatus(HttpStatus.CREATED)
    public CareDtos.SleepResponse startSleep(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID childId,
            @Valid @RequestBody CareDtos.SleepRequest request) {
        return dailyCareService.startSleep(userId(jwt), childId, request);
    }

    @PostMapping("/sleep/{sleepEntryId}/end")
    public CareDtos.SleepResponse endSleep(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID childId,
            @PathVariable UUID sleepEntryId,
            @Valid @RequestBody CareDtos.EndSleepRequest request) {
        return dailyCareService.endSleep(userId(jwt), childId, sleepEntryId, request);
    }

    @GetMapping("/notes")
    public List<CareDtos.DailyNoteResponse> listNotes(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID childId) {
        return dailyCareService.listDailyNotes(userId(jwt), childId);
    }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public CareDtos.DailyNoteResponse addNote(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID childId,
            @Valid @RequestBody CareDtos.DailyNoteRequest request) {
        return dailyCareService.addDailyNote(userId(jwt), childId, request);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}

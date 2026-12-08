package com.example.kindergarten.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public final class ChildDtos {
    private ChildDtos() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 200) String firstName,
            @NotBlank @Size(max = 200) String lastName,
            LocalDate birthDate,
            boolean photoConsent,
            UUID classGroupId) {
    }

    public record UpdateRequest(
            @NotBlank @Size(max = 200) String firstName,
            @NotBlank @Size(max = 200) String lastName,
            LocalDate birthDate,
            boolean photoConsent,
            LocalDate leftAt) {
    }

    public record Response(
            UUID id,
            String firstName,
            String lastName,
            LocalDate birthDate,
            boolean photoConsent,
            UUID classGroupId,
            String classGroupName,
            LocalDate leftAt) {
    }
}

package com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;
import java.util.UUID;

public record DropoutClassLearnerCommand(
        @JsonIgnore
        UUID classGroupId,
        @JsonIgnore
        UUID id,
        @NotBlank(message = "O motivo da desistência é obrigatório.")
        String reason,
        @PastOrPresent(message = "A data da desistência não pode estar no futuro.")
        LocalDate eventDate
) {
    public DropoutClassLearnerCommand withIds(UUID classGroupId, UUID id) {
        return new DropoutClassLearnerCommand(classGroupId, id, this.reason, this.eventDate);
    }
}

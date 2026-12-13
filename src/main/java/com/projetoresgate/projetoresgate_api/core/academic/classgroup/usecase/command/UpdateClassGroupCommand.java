package com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record UpdateClassGroupCommand(
        @JsonIgnore
        UUID id,
        @NotNull(message = "O programa é obrigatório")
        UUID programId,
        @NotNull(message = "A instituição é obrigatória")
        UUID institutionId,
        List<UUID> schoolGradeIds,
        @NotNull(message = "A previsão de alunos é obrigatória")
        @PositiveOrZero(message = "A previsão de alunos não pode ser negativa")
        Integer studentProjections,
        @NotNull(message = "A data de início é obrigatória")
        LocalDateTime startDate,
        @NotNull(message = "A duração do período letivo é obrigatória")
        @Min(value = 1, message = "A duração do período letivo deve ser de pelo menos 1 mês")
        Integer durationInMonths,
        @Size(max = 2000, message = "A observação não pode exceder 2000 caracteres")
        String note,
        Boolean active,
        @NotNull(message = "O ano letivo é obrigatório")
        @Min(value = 1900, message = "O ano letivo deve estar entre 1900 e 2100")
        @Max(value = 2100, message = "O ano letivo deve estar entre 1900 e 2100")
        Integer academicYear
) {
    public UpdateClassGroupCommand withId(UUID id) {
        return new UpdateClassGroupCommand(id, this.programId, this.institutionId, this.schoolGradeIds,
                this.studentProjections, this.startDate, this.durationInMonths, this.note, this.active, this.academicYear);
    }
}

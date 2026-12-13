package com.projetoresgate.projetoresgate_api.core.academic.learner.usecase.command;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record UpdateLearnerCommand(
        @JsonIgnore
        UUID id,
        @NotNull(message = "A pessoa física é obrigatória")
        UUID naturalPersonId,
        @NotNull(message = "O grupo familiar é obrigatório")
        UUID familyGroupId,
        UUID institutionId,
        UUID schoolGradeId,
        Boolean interestArts,
        @Min(value = 0, message = "O percentual da bolsa deve estar entre 0 e 100")
        @Max(value = 100, message = "O percentual da bolsa deve estar entre 0 e 100")
        Integer scholarshipPercentage,
        Integer academicYear,
        @Size(max = 255, message = "O nome da mãe não pode exceder 255 caracteres")
        String motherName,
        @Size(max = 255, message = "A matrícula escolar não pode exceder 255 caracteres")
        String schoolEnrollment,
        @Valid
        List<ResponsibleCommand> responsibleList
) {
    public UpdateLearnerCommand withId(UUID id) {
        return new UpdateLearnerCommand(id, this.naturalPersonId, this.familyGroupId, this.institutionId,
                this.schoolGradeId, this.interestArts, this.scholarshipPercentage, this.academicYear,
                this.motherName, this.schoolEnrollment, this.responsibleList);
    }
}
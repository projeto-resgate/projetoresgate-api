package com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.UUID;

public record ReactivateClassLearnerCommand(
        @JsonIgnore
        UUID classGroupId,
        @JsonIgnore
        UUID id,
        String note
) {
    public ReactivateClassLearnerCommand withIds(UUID classGroupId, UUID id) {
        return new ReactivateClassLearnerCommand(classGroupId, id, this.note);
    }
}

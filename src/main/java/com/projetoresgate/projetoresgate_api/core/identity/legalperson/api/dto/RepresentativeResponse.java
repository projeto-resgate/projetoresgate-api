package com.projetoresgate.projetoresgate_api.core.identity.legalperson.api.dto;

import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.domain.NaturalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.Representative;

import java.util.UUID;

import static java.util.Objects.isNull;

public record RepresentativeResponse(
        UUID naturalPersonId,
        String name,
        String cellphone,
        String phone,
        String email
) {
    public static RepresentativeResponse fromEntity(Representative representative) {
        if (isNull(representative)) {
            return null;
        }

        return new RepresentativeResponse(
                null,
                representative.getName(),
                representative.getCellphone(),
                representative.getPhone(),
                representative.getEmail()
        );
    }

    public static RepresentativeResponse fromNaturalPerson(UUID naturalPersonId, NaturalPerson person) {
        if (isNull(person)) {
            return new RepresentativeResponse(naturalPersonId, null, null, null, null);
        }
        return new RepresentativeResponse(person.getId(), person.getName(), person.getCellphone(), person.getPhone(),
                person.getEmail());
    }
}

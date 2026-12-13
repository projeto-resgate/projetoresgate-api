package com.projetoresgate.projetoresgate_api.core.identity.legalperson.api.dto;

import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.domain.NaturalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.Representative;
import com.projetoresgate.projetoresgate_api.core.identity.address.api.dto.AddressResponse;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.LegalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.enums.CompanyStatus;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.enums.RegistrationStatus;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static java.util.Objects.nonNull;

public record LegalPersonResponse(
        UUID id,
        String cnpj,
        String corporateName,
        String tradeName,
        String displayName,
        String mainCnaeCode,
        RegistrationStatus registrationStatus,
        CompanyStatus companyStatus,
        AddressResponse address,
        RepresentativeResponse representative,
        LocalDateTime dateCreated
) {
    public static LegalPersonResponse fromEntity(LegalPerson entity) {
        return fromEntity(entity, Map.of());
    }

    public static LegalPersonResponse fromEntity(LegalPerson entity, Map<UUID, NaturalPerson> representativePeople) {
        return new LegalPersonResponse(
                entity.getId(),
                entity.getCnpj(),
                entity.getCorporateName(),
                entity.getTradeName(),
                entity.getDisplayName(),
                entity.getMainCnaeCode(),
                entity.getRegistrationStatus(),
                entity.getCompanyStatus(),
                AddressResponse.fromEntity(entity.getAddress()),
                toRepresentativeResponse(entity.getRepresentative(), representativePeople),
                entity.getDateCreated()
        );
    }

    private static RepresentativeResponse toRepresentativeResponse(Representative representative,
                                                                   Map<UUID, NaturalPerson> people) {
        if (nonNull(representative) && representative.isNaturalPerson()) {
            return RepresentativeResponse.fromNaturalPerson(representative.getNaturalPersonId(),
                    LegalPersonResponseAssembler.personOf(representative, people));
        }
        return RepresentativeResponse.fromEntity(representative);
    }
}

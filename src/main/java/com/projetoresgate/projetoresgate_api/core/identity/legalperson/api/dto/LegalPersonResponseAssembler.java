package com.projetoresgate.projetoresgate_api.core.identity.legalperson.api.dto;

import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.LegalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.Representative;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.domain.NaturalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.repository.NaturalPersonRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;

/**
 * Monta as respostas de pessoa jurídica. Representante vinculado a uma pessoa física é exibido com os dados atuais
 * dela; as pessoas de uma página inteira são buscadas numa consulta só.
 */
@Component
public class LegalPersonResponseAssembler {

    private final NaturalPersonRepository naturalPersonRepository;

    public LegalPersonResponseAssembler(NaturalPersonRepository naturalPersonRepository) {
        this.naturalPersonRepository = naturalPersonRepository;
    }

    public LegalPersonResponse toResponse(LegalPerson entity) {
        return LegalPersonResponse.fromEntity(entity, findPeople(List.of(entity)));
    }

    public Page<LegalPersonResponse> toResponses(Page<LegalPerson> page) {
        Map<UUID, NaturalPerson> people = findPeople(page.getContent());
        return page.map(entity -> LegalPersonResponse.fromEntity(entity, people));
    }

    private Map<UUID, NaturalPerson> findPeople(Collection<LegalPerson> legalPersons) {
        List<UUID> ids = legalPersons.stream()
                .map(LegalPerson::getRepresentative)
                .filter(Objects::nonNull)
                .map(Representative::getNaturalPersonId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return naturalPersonRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(NaturalPerson::getId, Function.identity()));
    }

    static NaturalPerson personOf(Representative representative, Map<UUID, NaturalPerson> people) {
        return isNull(representative) || isNull(representative.getNaturalPersonId())
                ? null
                : people.get(representative.getNaturalPersonId());
    }
}

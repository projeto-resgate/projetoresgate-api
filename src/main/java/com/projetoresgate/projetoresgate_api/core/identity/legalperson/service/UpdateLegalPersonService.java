package com.projetoresgate.projetoresgate_api.core.identity.legalperson.service;

import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.repository.NaturalPersonRepository;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.Representative;
import com.projetoresgate.projetoresgate_api.core.identity.address.domain.Address;
import com.projetoresgate.projetoresgate_api.core.identity.address.usecase.command.AddressCommand;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.LegalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.repository.LegalPersonRepository;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.usecase.UpdateLegalPersonUseCase;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.usecase.command.UpdateLegalPersonCommand;
import com.projetoresgate.projetoresgate_api.infrastructure.exception.InternalException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Service
public class UpdateLegalPersonService implements UpdateLegalPersonUseCase {

    private final LegalPersonRepository repository;
    private final NaturalPersonRepository naturalPersonRepository;

    public UpdateLegalPersonService(LegalPersonRepository repository, NaturalPersonRepository naturalPersonRepository) {
        this.repository = repository;
        this.naturalPersonRepository = naturalPersonRepository;
    }

    @Override
    @Transactional
    public LegalPerson handle(UpdateLegalPersonCommand command) {
        ensureRepresentativePersonExists(command.representative());
        LegalPerson person = repository.findByIdOrThrow(command.id());

        String cnpj = command.cnpj();
        if (nonNull(cnpj) && !cnpj.isBlank() && repository.existsByCnpjAndIdNot(cnpj, person.getId())) {
            throw new InternalException("Já existe uma empresa cadastrada com este CNPJ.");
        }

        updateAddress(person, command.address());

        return repository.save(
                person.update()
                        .cnpj(cnpj)
                        .corporateName(command.corporateName())
                        .tradeName(command.tradeName())
                        .displayName(command.displayName())
                        .mainCnaeCode(command.mainCnaeCode())
                        .registrationStatus(command.registrationStatus())
                        .companyStatus(command.companyStatus())
                        .representative(command.representative())
                        .apply()
        );
    }

    private void updateAddress(LegalPerson person, AddressCommand command) {
        if (isNull(command)) {
            throw new InternalException("O endereço é obrigatório.");
        }

        Address current = nonNull(person.getAddress())
                ? person.getAddress()
                : Address.create(command.streetType(), command.streetName(), command.zipCode(), command.number(),
                command.referencePoint(), command.complement(), command.neighborhood(), command.city(),
                command.state());
        current.update()
                .streetType(command.streetType())
                .streetName(command.streetName())
                .zipCode(command.zipCode())
                .number(command.number())
                .referencePoint(command.referencePoint())
                .complement(command.complement())
                .neighborhood(command.neighborhood())
                .city(command.city())
                .state(command.state())
                .apply();

        if (!nonNull(person.getAddress())) {
            person.update().address(current).apply();
        }
    }

    private void ensureRepresentativePersonExists(Representative representative) {
        if (nonNull(representative) && representative.isNaturalPerson()) {
            naturalPersonRepository.findByIdOrThrow(representative.getNaturalPersonId());
        }
    }
}

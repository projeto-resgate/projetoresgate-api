package com.projetoresgate.projetoresgate_api.core.identity.legalperson.service;

import com.projetoresgate.projetoresgate_api.infrastructure.exception.ResourceNotFoundException;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.repository.NaturalPersonRepository;
import com.projetoresgate.projetoresgate_api.core.identity.address.usecase.command.AddressCommand;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.LegalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.Representative;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.enums.CompanyStatus;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.enums.RegistrationStatus;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.repository.LegalPersonRepository;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.usecase.command.CreateLegalPersonCommand;
import com.projetoresgate.projetoresgate_api.infrastructure.exception.InternalException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CreateLegalPersonService - Test")
class CreateLegalPersonServiceTest {

    @Mock
    private LegalPersonRepository repository;

    @Mock
    private NaturalPersonRepository naturalPersonRepository;

    @InjectMocks
    private CreateLegalPersonService service;

    private AddressCommand buildAddress() {
        return new AddressCommand(null, null, "01310-100", "1000", null, null, "Bela Vista", "São Paulo", "SP");
    }

    @Test
    @DisplayName("Deve criar pessoa jurídica com sucesso")
    void handle_ShouldCreateSuccessfully() {
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "Razão Social LTDA", "Nome Fantasia", "Display Name", "12345678000195", "6201-5/00",
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, buildAddress());

        when(repository.existsByCnpj(anyString())).thenReturn(false);
        when(repository.save(any(LegalPerson.class))).thenAnswer(i -> i.getArgument(0));

        LegalPerson created = service.handle(command);

        assertNotNull(created);
        assertNotNull(created.getId());
        assertEquals("12345678000195", created.getCnpj());
        assertEquals("Razão Social LTDA", created.getCorporateName());
        assertEquals("Nome Fantasia", created.getTradeName());
        assertEquals("Display Name", created.getDisplayName());
        assertEquals("6201500", created.getMainCnaeCode());
        assertEquals(RegistrationStatus.ACTIVE, created.getRegistrationStatus());
        assertEquals(CompanyStatus.ACTIVE, created.getCompanyStatus());
        assertNotNull(created.getAddress());
        assertNotNull(created.getAddress().getId());
        assertEquals("01310100", created.getAddress().getZipCode());
        assertEquals("São Paulo", created.getAddress().getCity());
        assertNull(created.getRepresentative());

        verify(repository).existsByCnpj("12345678000195");
        verify(repository).save(any(LegalPerson.class));
    }

    @Test
    @DisplayName("Deve criar pessoa jurídica normalizando o CNPJ formatado para apenas dígitos")
    void handle_ShouldNormalizeFormattedCnpj() {
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "Razão Social LTDA", null, null, "11.222.333/0001-81", null,
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, buildAddress());

        when(repository.existsByCnpj("11222333000181")).thenReturn(false);
        when(repository.save(any(LegalPerson.class))).thenAnswer(i -> i.getArgument(0));

        LegalPerson created = service.handle(command);

        assertNotNull(created);
        assertEquals("11222333000181", created.getCnpj());
        verify(repository).existsByCnpj("11222333000181");
        verify(repository).save(any(LegalPerson.class));
    }

    @Test
    @DisplayName("Deve criar pessoa jurídica com representante com sucesso")
    void handle_ShouldCreateWithRepresentative() {
        Representative representative = Representative.create("John Doe", "11988887777", "1133334444", "john@doe.com");
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "Razão Social LTDA", null, null, "12345678000195", null,
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, buildAddress(), representative);

        when(repository.existsByCnpj(anyString())).thenReturn(false);
        when(repository.save(any(LegalPerson.class))).thenAnswer(i -> i.getArgument(0));

        LegalPerson created = service.handle(command);

        assertNotNull(created);
        assertNotNull(created.getRepresentative());
        assertEquals("John Doe", created.getRepresentative().getName());
        assertEquals("john@doe.com", created.getRepresentative().getEmail());

        verify(repository).save(any(LegalPerson.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando o CNPJ já estiver cadastrado")
    void handle_ShouldFailWhenCnpjAlreadyInUse() {
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "Razão Social LTDA", null, null, "12345678000195", null,
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, buildAddress());

        when(repository.existsByCnpj("12345678000195")).thenReturn(true);

        InternalException exception = assertThrows(InternalException.class, () -> service.handle(command));
        assertEquals("Já existe uma empresa cadastrada com este CNPJ.", exception.getMessage());

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando o endereço não for informado")
    void handle_ShouldFailWhenAddressIsMissing() {
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "Razão Social LTDA", null, null, "12345678000195", null,
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, null);

        InternalException exception = assertThrows(InternalException.class, () -> service.handle(command));
        assertEquals("O endereço é obrigatório.", exception.getMessage());

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando o CNPJ não estiver cadastrado mas a validação de domínio falhar")
    void handle_ShouldFailWhenDomainValidationFails() {
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "", null, null, "12345678000195", null,
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, buildAddress());

        InternalException exception = assertThrows(InternalException.class, () -> service.handle(command));
        assertEquals("A razão social não pode ser vazia.", exception.getMessage());

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Representante vinculado: exige que a pessoa física exista e guarda só o vínculo")
    void handle_ShouldLinkRepresentativeToExistingNaturalPerson() {
        UUID personId = UUID.randomUUID();
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "Razão Social LTDA", null, null, "11222333000181", null,
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, buildAddress(), Representative.ofNaturalPerson(personId));

        when(repository.existsByCnpj(anyString())).thenReturn(false);
        when(repository.save(any(LegalPerson.class))).thenAnswer(i -> i.getArgument(0));

        LegalPerson created = service.handle(command);

        verify(naturalPersonRepository).findByIdOrThrow(personId);
        assertEquals(personId, created.getRepresentative().getNaturalPersonId());
    }

    @Test
    @DisplayName("Representante vinculado a pessoa física inexistente: 404 e nada é salvo")
    void handle_ShouldFailWhenRepresentativePersonDoesNotExist() {
        UUID personId = UUID.randomUUID();
        CreateLegalPersonCommand command = new CreateLegalPersonCommand(
                "Razão Social LTDA", null, null, "11222333000181", null,
                RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, buildAddress(), Representative.ofNaturalPerson(personId));

        when(naturalPersonRepository.findByIdOrThrow(personId))
                .thenThrow(new ResourceNotFoundException("Pessoa física não encontrada com ID: " + personId));

        assertThrows(ResourceNotFoundException.class, () -> service.handle(command));
        verify(repository, never()).save(any());
    }
}

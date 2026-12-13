package com.projetoresgate.projetoresgate_api.core.academic.classgroup.service;

import com.projetoresgate.projetoresgate_api.core.academic.classgroup.api.dto.ClassLearnerResponse;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.domain.ClassGroup;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.domain.ClassLearner;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.repository.ClassGroupRepository;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.repository.ClassLearnerRepository;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command.DropoutClassLearnerCommand;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command.ReactivateClassLearnerCommand;
import com.projetoresgate.projetoresgate_api.core.academic.learner.domain.Learner;
import com.projetoresgate.projetoresgate_api.core.academic.learner.domain.enums.LearnerStatus;
import com.projetoresgate.projetoresgate_api.core.academic.learner.repository.LearnerRepository;
import com.projetoresgate.projetoresgate_api.core.academic.learner.service.ReactivateLearnerService;
import com.projetoresgate.projetoresgate_api.core.academic.program.domain.Program;
import com.projetoresgate.projetoresgate_api.core.academic.program.domain.enums.ProgramStatus;
import com.projetoresgate.projetoresgate_api.core.academic.program.repository.ProgramRepository;
import com.projetoresgate.projetoresgate_api.core.identity.address.domain.Address;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.LegalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.enums.CompanyStatus;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.domain.enums.RegistrationStatus;
import com.projetoresgate.projetoresgate_api.core.identity.legalperson.repository.LegalPersonRepository;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.domain.NaturalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.repository.NaturalPersonRepository;
import com.projetoresgate.projetoresgate_api.shared.testcontainers.PostgresIntegrationTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@DisplayName("Desistência e reativação pela turma - Integração")
class ClassLearnerDropoutIntegrationTest extends PostgresIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger(500);

    @Autowired private LearnerRepository learnerRepository;
    @Autowired private NaturalPersonRepository naturalPersonRepository;
    @Autowired private ClassLearnerRepository classLearnerRepository;
    @Autowired private ClassGroupRepository classGroupRepository;
    @Autowired private ProgramRepository programRepository;
    @Autowired private LegalPersonRepository legalPersonRepository;
    @Autowired private EntityManager entityManager;

    private DropoutClassLearnerService dropoutService;
    private ReactivateClassLearnerService reactivateService;
    private ClassGroup classGroup;
    private ClassGroup otherClassGroup;
    private Learner learner;
    private ClassLearner link;
    private ClassLearner otherLink;

    private ClassGroup givenClassGroup() {
        int sequence = SEQUENCE.incrementAndGet();
        Program program = programRepository.save(Program.create("Programa " + sequence, null, ProgramStatus.ACTIVE, null));
        Address address = Address.create("Rua", "Das Flores", "60000-000", "100", null, null, "Centro", "Fortaleza", "CE");
        LegalPerson institution = legalPersonRepository.save(LegalPerson.create(
                String.format("%014d", 40000000000000L + sequence), "Escola " + sequence, null, "Escola " + sequence,
                null, RegistrationStatus.ACTIVE, CompanyStatus.ACTIVE, address, null));
        return classGroupRepository.save(ClassGroup.create(program.getId(), institution.getId(), 20,
                LocalDateTime.now().minusMonths(1), 6, null, "Turma " + sequence, List.of()));
    }

    @BeforeEach
    void setUp() {
        dropoutService = new DropoutClassLearnerService(classLearnerRepository, learnerRepository, naturalPersonRepository);
        ReactivateLearnerService reactivateLearnerService = new ReactivateLearnerService(learnerRepository, query -> null,
                new ActivateClassLearnerLinkService(classGroupRepository, classLearnerRepository, learnerRepository,
                        naturalPersonRepository));
        reactivateService = new ReactivateClassLearnerService(classLearnerRepository, learnerRepository,
                naturalPersonRepository, reactivateLearnerService);

        classGroup = givenClassGroup();
        otherClassGroup = givenClassGroup();
        int sequence = SEQUENCE.incrementAndGet();
        NaturalPerson person = naturalPersonRepository.save(NaturalPerson.create("Ana Souza " + sequence, null, null,
                "4399822" + String.format("%04d", sequence), null, null, null, null, null));
        learner = learnerRepository.save(Learner.create(person.getId(), null, null, false, null, 2026, null, null));
        link = classLearnerRepository.save(ClassLearner.create(classGroup, learner.getId()));
        otherLink = classLearnerRepository.save(ClassLearner.create(otherClassGroup, learner.getId()));
        entityManager.flush();
        entityManager.clear();
    }

    private ClassLearner reload(ClassLearner classLearner) {
        entityManager.flush();
        entityManager.clear();
        return classLearnerRepository.findById(classLearner.getId()).orElseThrow();
    }

    @Test
    @DisplayName("Desistência na turma desativa só o vínculo com ela, guardando motivo e data; cadastro e outra turma seguem ativos")
    void dropout_ShouldDeactivateOnlyThisLink() {
        ClassLearnerResponse response = dropoutService.handle(new DropoutClassLearnerCommand(
                classGroup.getId(), link.getId(), "  Conflito de horário  ", LocalDate.of(2026, 3, 10)));

        assertFalse(response.active());
        assertEquals("Conflito de horário", response.dropoutReason());
        ClassLearner saved = reload(link);
        assertFalse(saved.isActive());
        assertEquals(LocalDate.of(2026, 3, 10), saved.getDropoutDate());
        assertTrue(reload(otherLink).isActive());
        assertEquals(LearnerStatus.ACTIVE, learnerRepository.findByIdOrThrow(learner.getId()).getStatus());
        assertEquals("Conflito de horário", classLearnerRepository.findRowsByClassGroupId(classGroup.getId(), null, null,
                org.springframework.data.domain.PageRequest.of(0, 10)).getContent().getFirst().getDropoutReason());
    }

    @Test
    @DisplayName("Reativar na turma com cadastro ativo reativa só o vínculo e apaga motivo e data")
    void reactivate_ShouldOnlyActivateLinkWhenLearnerIsActive() {
        dropoutService.handle(new DropoutClassLearnerCommand(classGroup.getId(), link.getId(), "Viagem", null));
        reload(link);

        reactivateService.handle(new ReactivateClassLearnerCommand(classGroup.getId(), link.getId(), null));

        ClassLearner saved = reload(link);
        assertTrue(saved.isActive());
        assertNull(saved.getDropoutReason());
        assertNull(saved.getDropoutDate());
        assertTrue(learnerRepository.findByIdOrThrow(learner.getId()).getStatusHistory().isEmpty());
    }

    @Test
    @DisplayName("Reativar na turma um educando desistente no geral reativa o cadastro e só o vínculo desta turma")
    void reactivate_ShouldReactivateLearnerAndThisLinkWhenDroppedOut() {
        Learner dropped = learnerRepository.findByIdOrThrow(learner.getId());
        dropped.dropOut("Mudou de cidade", LocalDate.of(2026, 3, 1));
        learnerRepository.save(dropped);
        classLearnerRepository.deactivateByLearnerId(learner.getId());
        entityManager.flush();
        entityManager.clear();

        ClassLearnerResponse response = reactivateService.handle(
                new ReactivateClassLearnerCommand(classGroup.getId(), link.getId(), "Voltou"));

        assertTrue(response.active());
        assertEquals(LearnerStatus.ACTIVE, response.learnerStatus());
        assertTrue(reload(link).isActive());
        assertFalse(reload(otherLink).isActive());
        assertEquals(LearnerStatus.ACTIVE, learnerRepository.findByIdOrThrow(learner.getId()).getStatus());
    }

    @Test
    @DisplayName("Não deixa desistir duas vezes nem reativar quem já está ativo na turma")
    void shouldRejectRepeatedOperations() {
        assertThrows(IllegalStateException.class, () -> reactivateService.handle(
                new ReactivateClassLearnerCommand(classGroup.getId(), link.getId(), null)));

        dropoutService.handle(new DropoutClassLearnerCommand(classGroup.getId(), link.getId(), "Viagem", null));
        reload(link);

        assertThrows(IllegalStateException.class, () -> dropoutService.handle(
                new DropoutClassLearnerCommand(classGroup.getId(), link.getId(), "De novo", null)));
    }
}

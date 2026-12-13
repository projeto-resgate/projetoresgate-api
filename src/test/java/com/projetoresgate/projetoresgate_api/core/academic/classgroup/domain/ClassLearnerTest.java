package com.projetoresgate.projetoresgate_api.core.academic.classgroup.domain;

import com.projetoresgate.projetoresgate_api.infrastructure.exception.InternalException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ClassLearner - Entity Test")
class ClassLearnerTest {

    private ClassLearner givenLink() {
        ClassGroup classGroup = ClassGroup.create(UUID.randomUUID(), UUID.randomUUID(), 20,
                LocalDateTime.of(2026, 2, 1, 8, 0), 6, null, "Programa", List.of());
        return ClassLearner.create(classGroup, UUID.randomUUID());
    }

    @Test
    @DisplayName("Desistência na turma desativa o vínculo e guarda motivo (sem espaços nas pontas) e data")
    void dropOut_ShouldDeactivateAndKeepReasonAndDate() {
        ClassLearner link = givenLink();

        link.dropOut("  Conflito de horário ", LocalDate.of(2026, 3, 10));

        assertFalse(link.isActive());
        assertEquals("Conflito de horário", link.getDropoutReason());
        assertEquals(LocalDate.of(2026, 3, 10), link.getDropoutDate());
    }

    @Test
    @DisplayName("Sem data, a desistência na turma usa a data de hoje")
    void dropOut_ShouldDefaultToToday() {
        ClassLearner link = givenLink();

        link.dropOut("Viagem", null);

        assertEquals(LocalDate.now(), link.getDropoutDate());
    }

    @Test
    @DisplayName("Exige motivo, recusa data no futuro e vínculo já desativado")
    void dropOut_ShouldValidate() {
        ClassLearner link = givenLink();

        assertThrows(InternalException.class, () -> link.dropOut(" ", null));
        assertThrows(InternalException.class, () -> link.dropOut("Viagem", LocalDate.now().plusDays(1)));
        assertTrue(link.isActive());

        link.dropOut("Viagem", null);
        assertThrows(IllegalStateException.class, () -> link.dropOut("De novo", null));
    }

    @Test
    @DisplayName("Reativar o vínculo apaga motivo e data da desistência")
    void activate_ShouldClearDropout() {
        ClassLearner link = givenLink();
        link.dropOut("Viagem", null);

        link.activate();

        assertTrue(link.isActive());
        assertNull(link.getDropoutReason());
        assertNull(link.getDropoutDate());
    }
}

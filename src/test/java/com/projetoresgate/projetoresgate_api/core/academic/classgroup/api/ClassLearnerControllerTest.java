package com.projetoresgate.projetoresgate_api.core.academic.classgroup.api;

import com.projetoresgate.projetoresgate_api.config.security.WithMockCustomUser;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.api.dto.ClassLearnerResponse;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.CreateClassLearnerUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.DropoutClassLearnerUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.FindAllClassLearnersUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.ReactivateClassLearnerUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.SoftDeleteClassLearnerUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command.DropoutClassLearnerCommand;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command.ReactivateClassLearnerCommand;
import com.projetoresgate.projetoresgate_api.core.academic.learner.domain.enums.LearnerStatus;
import com.projetoresgate.projetoresgate_api.core.identity.user.repository.UserRepository;
import com.projetoresgate.projetoresgate_api.infrastructure.security.SecurityConfigurations;
import com.projetoresgate.projetoresgate_api.infrastructure.services.ITokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ClassLearnerController.class)
@Import(SecurityConfigurations.class)
@DisplayName("ClassLearnerController - Test")
class ClassLearnerControllerTest {

    private static final UUID CLASS_GROUP_ID = UUID.randomUUID();
    private static final UUID LINK_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private CreateClassLearnerUseCase createUseCase;
    @MockitoBean private SoftDeleteClassLearnerUseCase softDeleteUseCase;
    @MockitoBean private FindAllClassLearnersUseCase findAllUseCase;
    @MockitoBean private DropoutClassLearnerUseCase dropoutUseCase;
    @MockitoBean private ReactivateClassLearnerUseCase reactivateUseCase;
    @MockitoBean private UserDetailsService userDetailsService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private ITokenService tokenService;

    private static ClassLearnerResponse givenResponse(boolean active, String reason, LocalDate date) {
        return new ClassLearnerResponse(LINK_ID, CLASS_GROUP_ID, UUID.randomUUID(), "Ana Souza", null, null,
                LearnerStatus.ACTIVE, active, LocalDateTime.of(2026, 1, 10, 10, 0), reason, date);
    }

    @Test
    @WithMockCustomUser
    @DisplayName("POST /class-group/{id}/learner/{id}/dropout - Deve desativar o vínculo com motivo e data")
    void dropout_ShouldReturn200() throws Exception {
        when(dropoutUseCase.handle(any())).thenReturn(givenResponse(false, "Viagem", LocalDate.of(2026, 3, 10)));

        mockMvc.perform(post("/class-group/{classGroupId}/learner/{id}/dropout", CLASS_GROUP_ID, LINK_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"Viagem\", \"eventDate\": \"2026-03-10\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.dropoutReason").value("Viagem"))
                .andExpect(jsonPath("$.dropoutDate").value("2026-03-10"));

        ArgumentCaptor<DropoutClassLearnerCommand> captor = ArgumentCaptor.forClass(DropoutClassLearnerCommand.class);
        verify(dropoutUseCase).handle(captor.capture());
        assertEquals(CLASS_GROUP_ID, captor.getValue().classGroupId());
        assertEquals(LINK_ID, captor.getValue().id());
        assertEquals(LocalDate.of(2026, 3, 10), captor.getValue().eventDate());
    }

    @Test
    @WithMockCustomUser
    @DisplayName("POST .../dropout - Deve retornar 400 sem motivo")
    void dropout_ShouldReturn400WithoutReason() throws Exception {
        mockMvc.perform(post("/class-group/{classGroupId}/learner/{id}/dropout", CLASS_GROUP_ID, LINK_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("O motivo da desistência é obrigatório")));

        verify(dropoutUseCase, never()).handle(any());
    }

    @Test
    @WithMockCustomUser
    @DisplayName("POST .../reactivate - Deve aceitar corpo vazio e repassar a observação quando houver")
    void reactivate_ShouldReturn200() throws Exception {
        when(reactivateUseCase.handle(any())).thenReturn(givenResponse(true, null, null));

        mockMvc.perform(post("/class-group/{classGroupId}/learner/{id}/reactivate", CLASS_GROUP_ID, LINK_ID)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        mockMvc.perform(post("/class-group/{classGroupId}/learner/{id}/reactivate", CLASS_GROUP_ID, LINK_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\": \"Voltou\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<ReactivateClassLearnerCommand> captor = ArgumentCaptor.forClass(ReactivateClassLearnerCommand.class);
        verify(reactivateUseCase, times(2)).handle(captor.capture());
        assertNull(captor.getAllValues().get(0).note());
        assertEquals(LINK_ID, captor.getAllValues().get(0).id());
        assertEquals("Voltou", captor.getAllValues().get(1).note());
    }

    @Test
    @WithMockCustomUser
    @DisplayName("POST .../reactivate - Deve retornar 409 quando o educando já está ativo na turma")
    void reactivate_ShouldReturn409WhenAlreadyActive() throws Exception {
        when(reactivateUseCase.handle(any())).thenThrow(new IllegalStateException("O educando já está ativo nesta turma."));

        mockMvc.perform(post("/class-group/{classGroupId}/learner/{id}/reactivate", CLASS_GROUP_ID, LINK_ID)
                        .with(csrf()))
                .andExpect(status().isConflict());
    }
}

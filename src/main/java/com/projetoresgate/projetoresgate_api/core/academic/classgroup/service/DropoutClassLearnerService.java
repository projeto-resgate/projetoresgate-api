package com.projetoresgate.projetoresgate_api.core.academic.classgroup.service;

import com.projetoresgate.projetoresgate_api.core.academic.classgroup.api.dto.ClassLearnerResponse;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.domain.ClassLearner;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.repository.ClassLearnerRepository;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.DropoutClassLearnerUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command.DropoutClassLearnerCommand;
import com.projetoresgate.projetoresgate_api.core.academic.learner.domain.Learner;
import com.projetoresgate.projetoresgate_api.core.academic.learner.repository.LearnerRepository;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.domain.NaturalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.repository.NaturalPersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Desistência do educando em uma turma só: desativa o vínculo com esta turma e guarda motivo e data.
 * O cadastro do educando e os vínculos com outras turmas não mudam (a desistência geral é a de /learner/{id}/dropout).
 */
@Service
public class DropoutClassLearnerService implements DropoutClassLearnerUseCase {

    private final ClassLearnerRepository repository;
    private final LearnerRepository learnerRepository;
    private final NaturalPersonRepository naturalPersonRepository;

    public DropoutClassLearnerService(ClassLearnerRepository repository,
                                      LearnerRepository learnerRepository,
                                      NaturalPersonRepository naturalPersonRepository) {
        this.repository = repository;
        this.learnerRepository = learnerRepository;
        this.naturalPersonRepository = naturalPersonRepository;
    }

    @Override
    @Transactional
    public ClassLearnerResponse handle(DropoutClassLearnerCommand command) {
        ClassLearner classLearner = repository.findByIdAndClassGroupIdOrThrow(command.id(), command.classGroupId());
        classLearner.dropOut(command.reason(), command.eventDate());
        ClassLearner saved = repository.save(classLearner);

        Learner learner = learnerRepository.findByIdOrThrow(saved.getLearnerId());
        NaturalPerson person = naturalPersonRepository.findByIdOrThrow(learner.getNaturalPersonId());
        return ClassLearnerResponse.fromEntity(saved, person.getName(), person.getCpf(), person.getRg(),
                learner.getStatus());
    }
}

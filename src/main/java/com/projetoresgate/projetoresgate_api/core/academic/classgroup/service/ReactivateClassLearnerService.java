package com.projetoresgate.projetoresgate_api.core.academic.classgroup.service;

import com.projetoresgate.projetoresgate_api.core.academic.classgroup.api.dto.ClassLearnerResponse;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.domain.ClassLearner;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.repository.ClassLearnerRepository;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.ReactivateClassLearnerUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.classgroup.usecase.command.ReactivateClassLearnerCommand;
import com.projetoresgate.projetoresgate_api.core.academic.learner.domain.Learner;
import com.projetoresgate.projetoresgate_api.core.academic.learner.domain.enums.LearnerStatus;
import com.projetoresgate.projetoresgate_api.core.academic.learner.repository.LearnerRepository;
import com.projetoresgate.projetoresgate_api.core.academic.learner.usecase.ReactivateLearnerUseCase;
import com.projetoresgate.projetoresgate_api.core.academic.learner.usecase.command.ReactivateLearnerCommand;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.domain.NaturalPerson;
import com.projetoresgate.projetoresgate_api.core.identity.naturalperson.repository.NaturalPersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reativação pela tela da turma: se o educando tinha desistido de tudo, reativa o cadastro e o vínculo com esta
 * turma; se o cadastro já estava ativo, reativa só o vínculo. As outras turmas não mudam.
 */
@Service
public class ReactivateClassLearnerService implements ReactivateClassLearnerUseCase {

    private final ClassLearnerRepository repository;
    private final LearnerRepository learnerRepository;
    private final NaturalPersonRepository naturalPersonRepository;
    private final ReactivateLearnerUseCase reactivateLearnerUseCase;

    public ReactivateClassLearnerService(ClassLearnerRepository repository,
                                         LearnerRepository learnerRepository,
                                         NaturalPersonRepository naturalPersonRepository,
                                         ReactivateLearnerUseCase reactivateLearnerUseCase) {
        this.repository = repository;
        this.learnerRepository = learnerRepository;
        this.naturalPersonRepository = naturalPersonRepository;
        this.reactivateLearnerUseCase = reactivateLearnerUseCase;
    }

    @Override
    @Transactional
    public ClassLearnerResponse handle(ReactivateClassLearnerCommand command) {
        ClassLearner classLearner = repository.findByIdAndClassGroupIdOrThrow(command.id(), command.classGroupId());
        Learner learner = learnerRepository.findByIdOrThrow(classLearner.getLearnerId());

        if (classLearner.isActive() && learner.getStatus() != LearnerStatus.DROPPED_OUT) {
            throw new IllegalStateException("O educando já está ativo nesta turma.");
        }

        reactivateLearnerUseCase.handle(new ReactivateLearnerCommand(
                learner.getId(), command.note(), command.classGroupId()));

        ClassLearner saved = repository.findByIdAndClassGroupIdOrThrow(command.id(), command.classGroupId());
        Learner updated = learnerRepository.findByIdOrThrow(learner.getId());
        NaturalPerson person = naturalPersonRepository.findByIdOrThrow(updated.getNaturalPersonId());
        return ClassLearnerResponse.fromEntity(saved, person.getName(), person.getCpf(), person.getRg(),
                updated.getStatus());
    }
}

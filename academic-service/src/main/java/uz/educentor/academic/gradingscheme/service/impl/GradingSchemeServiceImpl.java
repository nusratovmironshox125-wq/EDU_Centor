package uz.educentor.academic.gradingscheme.service.impl;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.gradingscheme.dto.GradingSchemeRequest;
import uz.educentor.academic.gradingscheme.dto.GradingSchemeResponse;
import uz.educentor.academic.gradingscheme.entity.GradingScheme;
import uz.educentor.academic.gradingscheme.repository.GradingSchemeRepository;
import uz.educentor.academic.gradingscheme.service.GradingSchemeService;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradingSchemeServiceImpl implements GradingSchemeService {

    private final GradingSchemeRepository repository;

    @Override
    @Transactional
    public GradingSchemeResponse create(GradingSchemeRequest request) {
        if (repository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("Grading scheme name already exists");
        }
        GradingScheme scheme = new GradingScheme();
        scheme.setCode(request.code());
        scheme.setName(request.name().trim());
        scheme.setConfig(request.config() == null ? JsonNodeFactory.instance.objectNode() : request.config());
        return toResponse(repository.save(scheme));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GradingSchemeResponse> list(Pageable pageable) {
        return repository.findAll(pageable).map(GradingSchemeServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public GradingScheme getRequired(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Grading scheme", id));
    }

    private static GradingSchemeResponse toResponse(GradingScheme scheme) {
        return new GradingSchemeResponse(scheme.getId(), scheme.getCode(), scheme.getName(), scheme.getConfig());
    }
}

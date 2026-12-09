package uz.educentor.academic.gradingscheme.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.academic.gradingscheme.dto.GradingSchemeRequest;
import uz.educentor.academic.gradingscheme.dto.GradingSchemeResponse;
import uz.educentor.academic.gradingscheme.entity.GradingScheme;

import java.util.UUID;

public interface GradingSchemeService {

    GradingSchemeResponse create(GradingSchemeRequest request);

    Page<GradingSchemeResponse> list(Pageable pageable);

    GradingScheme getRequired(UUID id);
}

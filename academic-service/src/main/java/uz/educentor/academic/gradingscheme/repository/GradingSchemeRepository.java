package uz.educentor.academic.gradingscheme.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.academic.gradingscheme.entity.GradingScheme;

import java.util.UUID;

public interface GradingSchemeRepository extends JpaRepository<GradingScheme, UUID> {

    boolean existsByNameIgnoreCase(String name);
}

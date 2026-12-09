package uz.educentor.academic.subject.dto;

import java.util.UUID;

public record SubjectResponse(UUID id, String name, String description) {
}

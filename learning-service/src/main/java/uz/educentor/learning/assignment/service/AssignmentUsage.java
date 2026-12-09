package uz.educentor.learning.assignment.service;

import java.util.UUID;

/**
 * Implemented by features that hang data on an assignment (submissions, quiz attempts).
 * An assignment in use can not be deleted.
 */
public interface AssignmentUsage {

    boolean isUsed(UUID assignmentId);
}

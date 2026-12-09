package uz.educentor.common.security;

/**
 * Platform roles. Spring authorities are built as {@code ROLE_<name>}.
 */
public enum Role {
    ADMIN,
    TEACHER,
    STUDENT,
    PARENT;

    private static final String AUTHORITY_PREFIX = "ROLE_";

    public String authority() {
        return AUTHORITY_PREFIX + name();
    }
}

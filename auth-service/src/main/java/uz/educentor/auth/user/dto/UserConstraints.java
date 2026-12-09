package uz.educentor.auth.user.dto;

final class UserConstraints {

    /** Uzbek mobile number in international format, for example +998901234567. */
    static final String PHONE_REGEX = "^\\+998\\d{9}$";
    static final String PHONE_MESSAGE = "must look like +998901234567";
    static final int PASSWORD_MIN = 8;
    static final int PASSWORD_MAX = 72;

    private UserConstraints() {
    }
}

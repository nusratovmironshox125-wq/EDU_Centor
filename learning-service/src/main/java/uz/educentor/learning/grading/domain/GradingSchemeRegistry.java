package uz.educentor.learning.grading.domain;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Picks a {@link GradingScheme} by its code. New schemes are added as new classes (Open/Closed).
 */
public class GradingSchemeRegistry {

    private final Map<String, GradingScheme> schemes;

    public GradingSchemeRegistry(Collection<GradingScheme> schemes) {
        this.schemes = schemes.stream().collect(Collectors.toUnmodifiableMap(GradingScheme::code,
                Function.identity()));
    }

    public GradingScheme get(String code) {
        GradingScheme scheme = schemes.get(code);
        if (scheme == null) {
            throw new IllegalArgumentException("Unknown grading scheme " + code);
        }
        return scheme;
    }

    public Collection<GradingScheme> all() {
        return schemes.values();
    }
}

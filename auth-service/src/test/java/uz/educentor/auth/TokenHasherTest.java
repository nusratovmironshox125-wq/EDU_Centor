package uz.educentor.auth;

import org.junit.jupiter.api.Test;
import uz.educentor.auth.token.service.TokenHasher;

import static org.assertj.core.api.Assertions.assertThat;

class TokenHasherTest {

    @Test
    void newToken_twice_returnsDifferentUrlSafeValues() {
        String first = TokenHasher.newToken();
        String second = TokenHasher.newToken();

        assertThat(first).isNotEqualTo(second).matches("[A-Za-z0-9_-]{43}");
    }

    @Test
    void hash_sameInput_isStableHex() {
        assertThat(TokenHasher.hash("abc"))
                .isEqualTo(TokenHasher.hash("abc"))
                .hasSize(64)
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}

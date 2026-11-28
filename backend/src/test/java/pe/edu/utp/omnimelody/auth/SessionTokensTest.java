package pe.edu.utp.omnimelody.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SessionTokensTest {

    @Test
    void generaTokensHexadecimalesDe256BitsDistintos() {
        String first = SessionTokens.newToken();

        assertThat(first).matches("^[0-9a-f]{64}$");
        assertThat(SessionTokens.newToken()).isNotEqualTo(first);
    }

    @Test
    void elHashEsDeterministaYNoRevelaElToken() {
        String token = SessionTokens.newToken();

        assertThat(SessionTokens.sha256(token)).isEqualTo(SessionTokens.sha256(token)).isNotEqualTo(token).hasSize(64);
    }
}

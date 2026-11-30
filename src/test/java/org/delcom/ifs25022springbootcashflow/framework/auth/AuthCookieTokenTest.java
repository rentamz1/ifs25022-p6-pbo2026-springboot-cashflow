package org.delcom.ifs25022springbootcashflow.framework.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthCookieTokenTest {
    @Test
    void verifiesTokenCreatedForPositiveUserId() {
        assertEquals(42, AuthCookieToken.verify(AuthCookieToken.create(42)));
    }

    @Test
    void rejectsTokenWhenUserIdWasChanged() {
        String token = AuthCookieToken.create(42);

        assertNull(AuthCookieToken.verify("43" + token.substring(token.indexOf('.'))));
    }

    @Test
    void rejectsTokenWhenSignatureWasChanged() {
        String token = AuthCookieToken.create(42);
        int signatureStart = token.indexOf('.') + 1;
        char replacement = token.charAt(signatureStart) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, signatureStart) + replacement
                + token.substring(signatureStart + 1);

        assertNull(AuthCookieToken.verify(tampered));
    }

    @Test
    void rejectsLegacyNumericAndMalformedTokens() {
        assertNull(AuthCookieToken.verify("42"));
        assertNull(AuthCookieToken.verify("not-a-token"));
        assertNull(AuthCookieToken.verify(null));
    }

    @Test
    void requiresPositiveUserIdWhenCreatingToken() {
        assertThrows(IllegalArgumentException.class, () -> AuthCookieToken.create(0));
        assertThrows(IllegalArgumentException.class, () -> AuthCookieToken.create(null));
    }
}
package org.delcom.ifs25022springbootcashflow.framework.auth;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

final class AuthCookieToken {
    private static final String ALGORITHM = "HmacSHA256";
    private static final byte[] SECRET_KEY = new byte[32];

    static {
        new SecureRandom().nextBytes(SECRET_KEY);
    }

    private AuthCookieToken() {
    }

    static String create(Integer userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("ID pengguna tidak valid");
        }
        String id = userId.toString();
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(sign(id));
        return id + "." + signature;
    }

    static Integer verify(String token) {
        if (token == null) {
            return null;
        }
        int separator = token.indexOf('.');
        if (separator <= 0 || separator != token.lastIndexOf('.')) {
            return null;
        }

        String id = token.substring(0, separator);
        try {
            int userId = Integer.parseInt(id);
            if (userId <= 0) {
                return null;
            }
            byte[] providedSignature = Base64.getUrlDecoder()
                    .decode(token.substring(separator + 1));
            return MessageDigest.isEqual(sign(id), providedSignature) ? userId : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(SECRET_KEY, ALGORITHM));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Gagal memvalidasi cookie autentikasi", exception);
        }
    }
}
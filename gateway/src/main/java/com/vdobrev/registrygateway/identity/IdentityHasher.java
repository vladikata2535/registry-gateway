package com.vdobrev.registrygateway.identity;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class IdentityHasher {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    public IdentityHasher(HashingProperties properties) {
        this.key = new SecretKeySpec(properties.secret().getBytes(UTF_8), ALGORITHM);
    }

    String identityKey(IdentityQuery query) {
        return hmac("identity:" + query.personalNumber().value() + ":" + query.documentNumber());
    }

    String documentKey(String documentNumber) {
        return hmac("document:" + documentNumber);
    }

    private String hmac(String value) {
        try {
            var mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 is not available", e);
        }
    }
}

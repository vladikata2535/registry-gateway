package com.vdobrev.registrygateway.config;

import static java.nio.charset.StandardCharsets.UTF_8;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

final class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Api-Key";

    private static final String PRINCIPAL = "api-client";

    private final List<byte[]> validKeys;

    ApiKeyAuthenticationFilter(Collection<String> validKeys) {
        this.validKeys = validKeys.stream().map(key -> key.getBytes(UTF_8)).toList();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var presentedKey = request.getHeader(HEADER);
        if (presentedKey != null && isKnown(presentedKey.getBytes(UTF_8))) {
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(new PreAuthenticatedAuthenticationToken(
                    PRINCIPAL, null, AuthorityUtils.createAuthorityList("ROLE_API_CLIENT")));
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }

    private boolean isKnown(byte[] presentedKey) {
        var known = false;
        for (var validKey : validKeys) {
            known |= MessageDigest.isEqual(validKey, presentedKey);
        }
        return known;
    }
}

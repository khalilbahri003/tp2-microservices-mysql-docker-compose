package tn.isetkebili.account.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Protects the /internal/** money-movement endpoints with a shared
 * service token sent in the X-Internal-Token header.
 *
 * The expected token comes from the INTERNAL_API_TOKEN environment
 * variable and is required (fail-closed): when it is not set, every
 * /internal/** request is rejected.
 */
@Component
public class InternalTokenFilter extends OncePerRequestFilter {
    private final String expectedToken;

    public InternalTokenFilter(@Value("${internal.api.token:}") String expectedToken) {
        this.expectedToken = expectedToken == null ? "" : expectedToken;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/internal/")) {
            filterChain.doFilter(request, response);
            return;
        }
        String provided = request.getHeader("X-Internal-Token");
        boolean valid = !expectedToken.isBlank()
                && provided != null
                && MessageDigest.isEqual(expectedToken.getBytes(StandardCharsets.UTF_8),
                        provided.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Missing or invalid internal service token\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}

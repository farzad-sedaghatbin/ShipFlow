package com.github.farzadsedaghatbin.shipflow.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Confines guest accounts to the guest portal.
 *
 * <p>
 * Much of the API only asks that a caller is signed in, so a guest cannot be kept out endpoint by
 * endpoint. Instead everything is refused unless it is on the short list below, which also means a
 * new endpoint is closed to guests until someone adds it here on purpose. The raw request URI is
 * matched, so an encoded or decorated path simply fails to match.
 *
 * <p>
 * Not a {@code @Component}: it belongs in the security chain, after the JWT filter, and nowhere
 * else.
 */
public class GuestAccessFilter extends OncePerRequestFilter {

  private record Rule(String method, Pattern path) {
  }

  private static final List<Rule> ALLOWED = List.of(rule("GET", "/api/guest/project"),
      rule("GET", "/api/guest/roadmap"), rule("GET", "/api/guest/pitches/\\d+"), rule("PUT", "/api/guest/password"),
      rule("GET", "/api/auth/me"), rule("POST", "/api/auth/login"), rule("GET", "/api/preferences"), rule("GET", "/api/public/.*"));

  private static Rule rule(String method, String path) {
    return new Rule(method, Pattern.compile(path));
  }

  static boolean isAllowed(String method, String path) {
    return "OPTIONS".equals(method)
        || ALLOWED.stream().anyMatch(r -> r.method().equals(method) && r.path().matcher(path).matches());
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    boolean guest = auth != null
        && auth.getAuthorities().stream().anyMatch(a -> "ROLE_GUEST".equals(a.getAuthority()));
    String path = request.getRequestURI().substring(request.getContextPath().length());
    if (guest && !isAllowed(request.getMethod(), path)) {
      response.setStatus(HttpServletResponse.SC_FORBIDDEN);
      response.setContentType("application/json");
      response.getWriter().write("{\"message\":\"Guest accounts can only use the guest portal\"}");
      return;
    }
    filterChain.doFilter(request, response);
  }
}

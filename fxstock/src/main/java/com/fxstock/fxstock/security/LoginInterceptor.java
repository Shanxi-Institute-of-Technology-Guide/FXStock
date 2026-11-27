package com.fxstock.fxstock.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * Rejects requests to {@link LoginRequired} endpoints with 401 unless the session
 * holds a logged-in username.
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    /** Session attribute that holds the logged-in username. */
    public static final String SESSION_USER = "username";

    private static final String LOGIN_REQUIRED_BODY =
            "{\"success\":false,\"message\":\"Login required\",\"data\":null}";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod method) || !requiresLogin(method)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SESSION_USER) != null) {
            return true;
        }

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(LOGIN_REQUIRED_BODY);
        return false;
    }

    private static boolean requiresLogin(HandlerMethod method) {
        return method.hasMethodAnnotation(LoginRequired.class)
                || method.getBeanType().isAnnotationPresent(LoginRequired.class);
    }
}

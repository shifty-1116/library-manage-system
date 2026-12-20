package org.example.library.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

@WebFilter(filterName = "authFilter", urlPatterns = "/api/*")
public class AuthFilter extends HttpFilter {
    private static final Set<String> PUBLIC_PREFIXES = Set.of(
            "/api/login",
            "/api/register",
            "/api/change-password",
            "/api/logout",
            "/api/captcha"
    );

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getRequestURI();
        String ctx = req.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }
        if (isPublic(path)) {
            chain.doFilter(req, res);
            return;
        }
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loginUser") == null) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"ok\":false,\"message\":\"未登录\"}");
            return;
        }
        chain.doFilter(req, res);
    }

    private static boolean isPublic(String path) {
        for (String p : PUBLIC_PREFIXES) {
            if (path.equals(p)) {
                return true;
            }
        }
        return false;
    }
}

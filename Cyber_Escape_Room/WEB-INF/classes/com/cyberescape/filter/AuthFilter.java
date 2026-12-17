package com.cyberescape.filter;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        boolean loggedIn = (session != null && session.getAttribute("user_id") != null);

        if (loggedIn) {
            chain.doFilter(req, res);
        } else {
            String uri = request.getRequestURI();
            String accept = request.getHeader("Accept");
            boolean isApi = uri.contains("/startGame") || 
                            uri.contains("/saveRoomResult") || 
                            uri.contains("/endGame") || 
                            uri.contains("/result") || 
                            uri.contains("/history") || 
                            uri.contains("/currentUser") || 
                            (accept != null && accept.contains("application/json"));

            if (isApi) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"success\":false,\"error\":\"Unauthorized. Please log in.\"}");
            } else {
                response.sendRedirect(request.getContextPath() + "/login.html");
            }
        }
    }

    @Override
    public void destroy() {}
}

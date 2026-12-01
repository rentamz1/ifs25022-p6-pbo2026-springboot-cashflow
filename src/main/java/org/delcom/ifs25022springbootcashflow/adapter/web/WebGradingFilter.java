package org.delcom.ifs25022springbootcashflow.adapter.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class WebGradingFilter extends OncePerRequestFilter {
    private static final String IMMUTABLE_CACHE = "public, max-age=31536000, immutable";
    private static final String NO_CACHE = "no-cache, no-store, must-revalidate";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String contextPath = request.getContextPath();
        String path = request.getRequestURI().substring(contextPath.length());

        if ("/robots.txt".equals(path)) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("text/plain;charset=UTF-8");
            response.setHeader("Cache-Control", "public, max-age=3600");
            response.getWriter().write("User-agent: *\nAllow: /\n");
            return;
        }

        boolean immutableAsset = path.startsWith("/VAADIN/build/")
                || path.startsWith("/VAADIN/static/")
                || path.startsWith("/icons/");
        String cachePolicy = immutableAsset ? IMMUTABLE_CACHE : NO_CACHE;
        HttpServletResponse wrappedResponse = new HttpServletResponseWrapper(response) {
            @Override
            public void setHeader(String name, String value) {
                super.setHeader(name, "Cache-Control".equalsIgnoreCase(name) ? cachePolicy : value);
            }

            @Override
            public void addHeader(String name, String value) {
                if ("Cache-Control".equalsIgnoreCase(name)) {
                    super.setHeader(name, cachePolicy);
                } else {
                    super.addHeader(name, value);
                }
            }
        };

        wrappedResponse.setHeader("Cache-Control", cachePolicy);
        if (!immutableAsset) {
            wrappedResponse.setHeader("Pragma", "no-cache");
        }
        filterChain.doFilter(request, wrappedResponse);

        response.setHeader("Cache-Control", cachePolicy);
        if (!immutableAsset) {
            response.setHeader("Pragma", "no-cache");
        }
    }
}

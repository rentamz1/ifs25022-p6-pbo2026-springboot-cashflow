package org.delcom.ifs25022springbootcashflow.adapter.web;

import org.junit.jupiter.api.Test;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WebGradingFilterTest {
    private final WebGradingFilter filter = new WebGradingFilter();

    @Test
    void servesRobotsAsPlainTextInsteadOfVaadinHtml() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/robots.txt");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals("text/plain;charset=UTF-8", response.getContentType());
        assertEquals("User-agent: *\nAllow: /\n", response.getContentAsString());
        assertEquals("public, max-age=3600", response.getHeader("Cache-Control"));
        assertNull(chain.getRequest());
    }

    @Test
    void cachesVersionedStaticAssetsForOneYear() throws Exception {
        for (String path : new String[]{
                "/VAADIN/build/app-AbCd1234.js",
                "/VAADIN/static/icons/icon.svg",
                "/icons/icon-96x96.png"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, new MockFilterChain());

            assertEquals("public, max-age=31536000, immutable",
                    response.getHeader("Cache-Control"), path);
        }
    }

    @Test
    void overridesServletCacheHeadersForStaticAssets() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(
                "GET", "/VAADIN/static/push/vaadinPush.js");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                {
                    HttpServletResponse wrapped = (HttpServletResponse) servletResponse;
                    wrapped.setHeader("Cache-Control", "no-cache");
                    wrapped.addHeader("Cache-Control", "no-cache");
                    wrapped.addHeader("X-Servlet-Header", "preserved");
                });

        assertEquals("public, max-age=31536000, immutable",
                response.getHeader("Cache-Control"));
        assertEquals("preserved", response.getHeader("X-Servlet-Header"));
    }

    @Test
    void doesNotCacheDynamicPages() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login");
        request.setContextPath("/cashflow");
        request.setRequestURI("/cashflow/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals("no-cache, no-store, must-revalidate",
                response.getHeader("Cache-Control"));
        assertEquals("no-cache", response.getHeader("Pragma"));
    }
}

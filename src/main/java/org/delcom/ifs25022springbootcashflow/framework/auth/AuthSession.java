package org.delcom.ifs25022springbootcashflow.framework.auth;

import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletResponse;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;

public final class AuthSession {
    public static final String LOGGED_OUT_KEY = "CASHFLOW_LOGGED_OUT";
    public static final String SESSION_KEY = "CASHFLOW_USER_ID";
    public static final String COOKIE_NAME = "cashflow_uid";

    private AuthSession() {
    }

    public static void login(User user) {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(SESSION_KEY, user.getId());
        session.setAttribute(LOGGED_OUT_KEY, false);
        VaadinServletRequest servletRequest = VaadinServletRequest.getCurrent();
        // Dipanggil dari ui.access() (thread async) request bisa null; sesi Vaadin tetap menyimpan login.
        if (servletRequest == null) {
            return;
        }
        HttpServletRequest request = servletRequest.getHttpServletRequest();
        HttpSession httpSession = request.getSession(true);
        httpSession.setAttribute(SESSION_KEY, user.getId());
        VaadinServletResponse response = VaadinServletResponse.getCurrent();
        if (response != null) {
            Cookie cookie = new Cookie(COOKIE_NAME, AuthCookieToken.create(user.getId()));
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            cookie.setSecure(request.isSecure());
            cookie.setAttribute("SameSite", "Lax");
            response.getHttpServletResponse().addCookie(cookie);
        }
    }

    public static void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(SESSION_KEY, null);
        session.setAttribute(LOGGED_OUT_KEY, true);
        VaadinServletRequest servletRequest = VaadinServletRequest.getCurrent();
        if (servletRequest == null) {
            return;
        }
        HttpServletRequest request = servletRequest.getHttpServletRequest();
        HttpSession httpSession = request.getSession(false);
        if (httpSession != null) {
            httpSession.removeAttribute(SESSION_KEY);
        }
        VaadinServletResponse response = VaadinServletResponse.getCurrent();
        if (response != null) {
            Cookie cookie = new Cookie(COOKIE_NAME, "");
            cookie.setMaxAge(0);
            cookie.setPath("/");
            cookie.setHttpOnly(true);
            cookie.setSecure(request.isSecure());
            cookie.setAttribute("SameSite", "Lax");
            response.getHttpServletResponse().addCookie(cookie);
        }
    }

    public static User currentUser(IUserRepository repository) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return null;
        }
        if (Boolean.TRUE.equals(session.getAttribute(LOGGED_OUT_KEY))) {
            return null;
        }
        Integer id = (Integer) session.getAttribute(SESSION_KEY);
        if (id == null) {
            VaadinServletRequest request = VaadinServletRequest.getCurrent();
            if (request != null) {
                HttpSession httpSession = request.getHttpServletRequest().getSession(false);
                if (httpSession != null) {
                    id = (Integer) httpSession.getAttribute(SESSION_KEY);
                }
            }
        }
        if (id == null && VaadinServletRequest.getCurrent() != null) {
            Cookie[] cookies = VaadinServletRequest.getCurrent().getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if (COOKIE_NAME.equals(cookie.getName())) {
                        id = AuthCookieToken.verify(cookie.getValue());
                        if (id == null) {
                            return null;
                        }
                    }
                }
            }
        }
        if (id == null) {
            return null;
        }
        User user = repository.findById(id).orElse(null);
        if (user != null) {
            session.setAttribute(SESSION_KEY, user.getId());
        }
        return user;
    }

    public static boolean isLoggedIn(IUserRepository repository) {
        return currentUser(repository) != null;
    }
}

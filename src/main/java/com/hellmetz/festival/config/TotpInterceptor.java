package com.hellmetz.festival.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Double authentification (le mot de passe est déjà validé par Spring Security) :
 *  - si le code TOTP n'a pas encore été tapé : toutes les pages renvoient vers /totp/verifier ;
 *  - si un ADMIN ou un ORGANISATEUR n'a pas encore activé la 2FA : toutes les pages renvoient vers /totp.
 */
public class TotpInterceptor implements HandlerInterceptor {

    /** En session : le code TOTP doit être demandé. */
    public static final String CODE_A_VERIFIER = "TOTP_CODE_A_VERIFIER";

    /** En session : la 2FA est obligatoire et pas encore activée. */
    public static final String A_CONFIGURER = "TOTP_A_CONFIGURER";

    /** La double authentification est obligatoire pour les administrateurs et les organisateurs. */
    public static boolean estObligatoire(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        for (GrantedAuthority autorite : authentication.getAuthorities()) {
            if (autorite.getAuthority().equals("ROLE_ADMIN")) {
                return true;
            } else if (autorite.getAuthority().equals("ROLE_ORGANISATEUR")) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request,
                             @NonNull HttpServletResponse response,
                             @NonNull Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return true;
        }

        // 1. Code TOTP pas encore tapé
        if (Boolean.TRUE.equals(session.getAttribute(CODE_A_VERIFIER))) {
            response.sendRedirect(request.getContextPath() + "/totp/verifier");
            return false;
        }

        // 2. 2FA obligatoire pas encore activée : seules les pages /totp sont autorisées
        String adresse = request.getRequestURI().substring(request.getContextPath().length());
        if (Boolean.TRUE.equals(session.getAttribute(A_CONFIGURER)) && !adresse.startsWith("/totp")) {
            response.sendRedirect(request.getContextPath() + "/totp");
            return false;
        }

        return true;
    }
}

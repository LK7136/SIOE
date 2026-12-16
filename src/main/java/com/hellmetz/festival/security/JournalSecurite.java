package com.hellmetz.festival.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.context.event.EventListener;

import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;

import org.springframework.security.web.authentication.WebAuthenticationDetails;

@Component
public class JournalSecurite {

    private static final Logger SECURITE =
            LoggerFactory.getLogger("SECURITE");

    @EventListener
    public void surConnexionReussie(AuthenticationSuccessEvent evenement) {

        var authentication = evenement.getAuthentication();

        String utilisateur = AssainisseurJournal.nettoyer(
                authentication.getName());

        String ip = extraireIp(authentication.getDetails());

        SECURITE.info("AUTH_SUCCES utilisateur={} ip={}",
                utilisateur, ip);
    }

    @EventListener
    public void surEchecConnexion(AbstractAuthenticationFailureEvent evenement) {

        var authentication = evenement.getAuthentication();

        String utilisateur = AssainisseurJournal.nettoyer(
                authentication.getName());

        String ip = extraireIp(authentication.getDetails());

        String cause = AssainisseurJournal.nettoyer(
                evenement.getException().getClass().getSimpleName());

        SECURITE.warn("AUTH_ECHEC utilisateur={} ip={} cause={}",
                utilisateur, ip, cause);
    }

    @EventListener
    public void surDeconnexion(LogoutSuccessEvent evenement) {

        var authentication = evenement.getAuthentication();

        String utilisateur = AssainisseurJournal.nettoyer(
                authentication.getName());

        String ip = extraireIp(authentication.getDetails());

        SECURITE.info("DECONNEXION utilisateur={} ip={}",
                utilisateur, ip);
    }

    private String extraireIp(Object details) {

        if (details instanceof WebAuthenticationDetails webDetails) {
            return AssainisseurJournal.nettoyer(
                    webDetails.getRemoteAddress());
        }

        return "-";
    }
}

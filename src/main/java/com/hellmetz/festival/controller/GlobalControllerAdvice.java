package com.hellmetz.festival.controller;

import com.hellmetz.festival.model.Utilisateur;
import com.hellmetz.festival.parametre.CodesParametres;
import com.hellmetz.festival.repository.UtilisateurRepository;
import com.hellmetz.festival.service.ParametreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalControllerAdvice {

    private static final String DEFAULT_APP_NOM = "SIOE";
    private static final String DEFAULT_THEME = "Sombre";

    @Autowired
    private ParametreService parametreService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @ModelAttribute("utilisateurConnecte")
    public Utilisateur getUtilisateurConnecte(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return utilisateurRepository.findByIdentifiant(authentication.getName()).orElse(null);
    }

    @ModelAttribute
    public void ajouterParametresGlobaux(Model model) {
        model.addAttribute("theme", parametreService.getString(CodesParametres.AFFICHAGE_THEME, DEFAULT_THEME));
        model.addAttribute("appNom", parametreService.getString(CodesParametres.APP_NOM, DEFAULT_APP_NOM));
        model.addAttribute("appLogo", parametreService.getLogoUrl());
        model.addAttribute("hasCustomLogo", parametreService.hasCustomLogo());
    }
}
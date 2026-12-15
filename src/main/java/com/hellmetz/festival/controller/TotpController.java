package com.hellmetz.festival.controller;

import com.hellmetz.festival.config.TotpInterceptor;
import com.hellmetz.festival.model.Utilisateur;
import com.hellmetz.festival.repository.UtilisateurRepository;
import com.hellmetz.festival.service.TotpService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Double authentification TOTP (Google Authenticator).
 *  - /totp           : activer / désactiver pour l'utilisateur connecté
 *  - /totp/verifier  : saisie du code après le mot de passe
 *  - /festival/utilisateurs/{id}/reinitialiser-totp : l'admin désactive le TOTP d'un compte (téléphone perdu)
 */
@Controller
public class TotpController {

    private static final String SECRET_EN_COURS = "TOTP_SECRET_EN_COURS"; // clé pas encore confirmée
    private static final String NB_ESSAIS = "TOTP_NB_ESSAIS";
    private static final int ESSAIS_MAX = 5;

    @Autowired
    private TotpService totpService;
    @Autowired
    private UtilisateurRepository utilisateurRepository;

    private Utilisateur utilisateurConnecte(Principal principal) {
        if (principal == null) {
            return null;
        }
        return utilisateurRepository.findByIdentifiant(principal.getName()).orElse(null);
    }

    // ------------------------------------------------------------------
    // Activation / désactivation
    // ------------------------------------------------------------------

    @GetMapping("/totp")
    public String page(Model model, Principal principal, HttpSession session, Authentication authentication) {
        Utilisateur utilisateur = utilisateurConnecte(principal);
        if (utilisateur == null) {
            return "redirect:/login";
        }

        boolean actif = Boolean.TRUE.equals(utilisateur.getTotpActif());
        model.addAttribute("totpActif", actif);
        // ADMIN et ORGANISATEUR : 2FA obligatoire (pas de bouton Désactiver)
        model.addAttribute("obligatoire", TotpInterceptor.estObligatoire(authentication));

        if (!actif) {
            // On garde la même clé tant que l'activation n'est pas confirmée
            // (sinon le QR code changerait à chaque erreur de saisie)
            String secret = (String) session.getAttribute(SECRET_EN_COURS);
            if (secret == null) {
                secret = totpService.genererSecret();
                session.setAttribute(SECRET_EN_COURS, secret);
            }
            Object appNom = model.getAttribute("appNom");
            String nomApplication = (appNom != null) ? appNom.toString() : "SIOE";
            model.addAttribute("qrCode", totpService.genererQrCode(utilisateur.getIdentifiant(), nomApplication, secret));
            model.addAttribute("secret", secret);
        }

        model.addAttribute("pageTitle", "Double authentification");
        return "totp/activer";
    }

    @PostMapping("/totp/activer")
    public String activer(@RequestParam String code, Principal principal,
                          HttpSession session, RedirectAttributes flash) {
        Utilisateur utilisateur = utilisateurConnecte(principal);
        String secret = (String) session.getAttribute(SECRET_EN_COURS);

        if (utilisateur == null || secret == null) {
            return "redirect:/totp";
        }

        if (totpService.codeValide(secret, code)) {
            utilisateur.setSecretTotp(secret);
            utilisateur.setTotpActif(true);
            utilisateurRepository.save(utilisateur);
            session.removeAttribute(SECRET_EN_COURS);

            // Si l'activation était obligatoire : on débloque le site et on va au tableau de bord
            if (Boolean.TRUE.equals(session.getAttribute(TotpInterceptor.A_CONFIGURER))) {
                session.removeAttribute(TotpInterceptor.A_CONFIGURER);
                return "redirect:/dashboard";
            }
            flash.addFlashAttribute("message", "Double authentification activée.");
        } else {
            flash.addFlashAttribute("erreur", "Code incorrect. Vérifiez l'heure de votre téléphone et réessayez.");
        }
        return "redirect:/totp";
    }

    @PostMapping("/totp/desactiver")
    public String desactiver(@RequestParam String code, Principal principal,
                             Authentication authentication, RedirectAttributes flash) {
        Utilisateur utilisateur = utilisateurConnecte(principal);
        if (utilisateur == null) {
            return "redirect:/totp";
        }

        // Obligatoire pour ADMIN et ORGANISATEUR : impossible de la désactiver soi-même
        if (TotpInterceptor.estObligatoire(authentication)) {
            flash.addFlashAttribute("erreur", "La double authentification est obligatoire pour votre rôle.");
            return "redirect:/totp";
        }

        // On demande un code pour être sûr que c'est bien le propriétaire du compte
        if (totpService.codeValide(utilisateur.getSecretTotp(), code)) {
            utilisateur.setSecretTotp(null);
            utilisateur.setTotpActif(false);
            utilisateurRepository.save(utilisateur);
            flash.addFlashAttribute("message", "Double authentification désactivée.");
        } else {
            flash.addFlashAttribute("erreur", "Code incorrect.");
        }
        return "redirect:/totp";
    }

    // ------------------------------------------------------------------
    // Saisie du code à la connexion
    // ------------------------------------------------------------------

    @GetMapping("/totp/verifier")
    public String pageVerifier(HttpSession session) {
        // Pas de code à vérifier : on va directement au tableau de bord
        if (!Boolean.TRUE.equals(session.getAttribute(TotpInterceptor.CODE_A_VERIFIER))) {
            return "redirect:/dashboard";
        }
        return "totp/verifier";
    }

    @PostMapping("/totp/verifier")
    public String verifier(@RequestParam String code, Principal principal,
                           HttpSession session, Model model) {
        Utilisateur utilisateur = utilisateurConnecte(principal);

        if (utilisateur != null && totpService.codeValide(utilisateur.getSecretTotp(), code)) {
            // Code bon : l'utilisateur a accès à tout le site
            session.removeAttribute(TotpInterceptor.CODE_A_VERIFIER);
            session.removeAttribute(NB_ESSAIS);
            return "redirect:/dashboard";
        }

        // Code faux : on compte les essais
        Integer essais = (Integer) session.getAttribute(NB_ESSAIS);
        if (essais == null) {
            essais = 0;
        }
        essais = essais + 1;

        if (essais >= ESSAIS_MAX) {
            // Trop d'essais : on déconnecte
            SecurityContextHolder.clearContext();
            session.invalidate();
            return "redirect:/login?logout";
        }

        session.setAttribute(NB_ESSAIS, essais);
        model.addAttribute("erreur", "Code incorrect (" + essais + "/" + ESSAIS_MAX + ").");
        return "totp/verifier";
    }

    // ------------------------------------------------------------------
    // Administrateur : réinitialiser le TOTP d'un compte (téléphone perdu)
    // Sous /festival/** : réservé au rôle ADMIN par SecurityConfig
    // ------------------------------------------------------------------

    @PostMapping("/festival/utilisateurs/{id}/reinitialiser-totp")
    public String reinitialiser(@PathVariable Long id, RedirectAttributes flash) {
        Utilisateur utilisateur = utilisateurRepository.findById(id).orElse(null);
        if (utilisateur != null) {
            utilisateur.setSecretTotp(null);
            utilisateur.setTotpActif(false);
            utilisateurRepository.save(utilisateur);
            flash.addFlashAttribute("succes", "Double authentification réinitialisée pour " + utilisateur.getIdentifiant() + ".");
        }
        return "redirect:/festival/utilisateurs/liste";
    }
}

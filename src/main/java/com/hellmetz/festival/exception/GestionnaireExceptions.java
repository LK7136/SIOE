package com.hellmetz.festival.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.UUID;

@ControllerAdvice
public class GestionnaireExceptions {

    private static final Logger log = LoggerFactory.getLogger(GestionnaireExceptions.class);
    private static final String VUE_ERREUR = "error/erreur";

    @ExceptionHandler({RessourceIntrouvableException.class, NoResourceFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleIntrouvable(Exception ex, Model model) {
        return preparer(ex, model, HttpStatus.NOT_FOUND,
                "Page ou ressource introuvable",
                ex instanceof RessourceIntrouvableException ? ex.getMessage()
                        : "La page demandée n'existe pas.");
    }

    @ExceptionHandler(RegleMetierException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleRegleMetier(RegleMetierException ex, Model model) {
        return preparer(ex, model, HttpStatus.CONFLICT,
                "Opération impossible", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleTypeInvalide(MethodArgumentTypeMismatchException ex, Model model) {
        return preparer(ex, model, HttpStatus.BAD_REQUEST,
                "Requête invalide",
                "Le paramètre « " + ex.getName() + " » a une valeur incorrecte.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public String handleUploadTropGros(MaxUploadSizeExceededException ex, Model model) {
        return preparer(ex, model, HttpStatus.PAYLOAD_TOO_LARGE,
                "Fichier trop volumineux",
                "Le fichier dépasse la taille maximale autorisée (10 Mo).");
    }

    // Filet de sécurité : toute autre exception => 500
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleErreurInattendue(Exception ex, Model model) throws Exception {
        // Ne pas intercepter les erreurs de sécurité : Spring Security doit les traiter
        if (ex instanceof org.springframework.security.access.AccessDeniedException) {
            throw ex;
        }
        return preparer(ex, model, HttpStatus.INTERNAL_SERVER_ERROR,
                "Erreur interne",
                "Une erreur inattendue est survenue. Communiquez le code ci-dessous au support.");
    }

    // ---------- Méthode commune ----------

    private String preparer(Exception ex, Model model, HttpStatus status,
                            String titre, String message) {
        String idCorrelation = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        if (status.is5xxServerError()) {
            log.error("[{}] {} - {}", idCorrelation, ex.getClass().getSimpleName(), ex.getMessage(), ex);
        } else {
            log.warn("[{}] {} - {}", idCorrelation, ex.getClass().getSimpleName(), ex.getMessage());
        }

        model.addAttribute("status", status.value());
        model.addAttribute("titre", titre);
        model.addAttribute("message", message);
        model.addAttribute("idCorrelation", idCorrelation);
        return VUE_ERREUR;
    }
}

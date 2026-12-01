package com.hellmetz.festival.controller;

import com.hellmetz.festival.service.PlanningService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Rubrique « Planning » : timeline (diagramme de Gantt) des concerts et balances
 * d'une journée de festival, une ligne par scène.
 *
 * Accessible à tout utilisateur connecté, comme le tableau de bord
 * (règle anyRequest().authenticated() de SecurityConfig).
 */
@Controller
public class PlanningController {

    private final PlanningService planningService;

    public PlanningController(PlanningService planningService) {
        this.planningService = planningService;
    }

    /**
     * GET /planning             : journée en cours (ou 1er jour du festival)
     * GET /planning?jour=2026-07-03 : journée demandée
     */
    @GetMapping("/planning")
    public String planning(@RequestParam(required = false) String jour, Model model) {
        model.addAttribute("vue", planningService.construire(lireDate(jour)));
        model.addAttribute("pageTitle", "Planning");
        model.addAttribute("activeMenu", "planning");
        return "planning/index";
    }

    /**
     * Lit la date passée dans l'URL (format AAAA-MM-JJ).
     * Une date absente ou mal écrite affiche la journée par défaut au lieu d'une page d'erreur.
     */
    private static LocalDate lireDate(String jour) {
        if (jour == null || jour.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(jour.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}

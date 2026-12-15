package com.hellmetz.festival.concert;

import java.util.List;

/**
 * Les concerts d'une même journée : un en-tête « Lundi 30 novembre 2026 » dans le tableau.
 *
 * @param titre  jour mis en forme (ou « Date non renseignée »)
 * @param lignes concerts du jour, triés par heure puis par scène
 */
public record JourConcerts(String titre, List<LigneConcert> lignes) {

    /** « 1 concert », « 4 concerts ». */
    public String nombre() {
        return lignes.size() + (lignes.size() > 1 ? " concerts" : " concert");
    }
}

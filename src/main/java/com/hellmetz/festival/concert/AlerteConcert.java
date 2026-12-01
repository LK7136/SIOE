package com.hellmetz.festival.concert;

/**
 * Une anomalie détectée sur un concert, affichée dans la liste des concerts.
 *
 * @param message texte affiché sous le groupe (« Chevauche le concert de Alcest… »)
 * @param grave   true si l'enregistrement du concert serait refusé en l'état
 *                (conflit de créneau) ; false pour un simple avertissement
 */
public record AlerteConcert(String message, boolean grave) {
}

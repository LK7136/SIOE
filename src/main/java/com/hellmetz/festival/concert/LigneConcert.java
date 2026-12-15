package com.hellmetz.festival.concert;

import com.hellmetz.festival.model.Concert;

import java.util.List;

/**
 * Une ligne de la liste des concerts, prête à être affichée :
 * le concert, ses horaires déjà mis en forme et ses alertes.
 *
 * @param concert l'entité (pour l'id, la scène, le groupe, le statut, les décibels)
 * @param horaire « 15h00 – 15h45 »
 * @param duree   « 45 min », « 1h30 » (vide si une heure manque)
 * @param balance « 09h00 – 09h45 », précédé du jour si la balance n'a pas lieu
 *                le même jour que le concert ; vide si aucune balance
 * @param alertes anomalies détectées (liste vide si tout va bien)
 */
public record LigneConcert(Concert concert, String horaire, String duree, String balance,
                           List<AlerteConcert> alertes) {

    public boolean aAlerte() {
        return !alertes.isEmpty();
    }

    /** Au moins une alerte grave : la ligne est mise en évidence en rouge. */
    public boolean aAlerteGrave() {
        return alertes.stream().anyMatch(AlerteConcert::grave);
    }
}

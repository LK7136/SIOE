package com.hellmetz.festival.concert;

/**
 * Filtres de la liste des concerts, reçus en paramètres GET
 * (/concerts/liste?q=...&scene=...&sansGroupe=true&avecAlerte=true).
 *
 * @param recherche  texte cherché dans le nom du groupe ou de la scène (vide = pas de filtre)
 * @param sceneId    identifiant de la scène (null = toutes les scènes)
 * @param sansGroupe true pour ne garder que les concerts sans groupe
 * @param avecAlerte true pour ne garder que les concerts qui ont au moins une alerte
 */
public record FiltreConcerts(String recherche, Long sceneId, boolean sansGroupe, boolean avecAlerte) {

    /** Au moins un filtre est actif (sert à adapter le message « aucun résultat »). */
    public boolean estActif() {
        return (recherche != null && !recherche.isBlank()) || sceneId != null || sansGroupe || avecAlerte;
    }
}

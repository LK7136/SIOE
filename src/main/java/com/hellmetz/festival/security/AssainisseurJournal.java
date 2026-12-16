package com.hellmetz.festival.security;



public class AssainisseurJournal {

    public static String nettoyer(String valeur) {

        if (valeur == null || valeur.isEmpty()) {
            return "-";
        }

        valeur = valeur.replaceAll("[\\r\\n\\t ]", "_");

        if (valeur.length() > 64) {
            valeur = valeur.substring(0, 64);
        }

        return valeur;
    }
}



package com.hellmetz.festival.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AssainisseurJournalTest {

    @Test
    void identifiantOrdinaireInchange() {
        assertEquals("eiden123", AssainisseurJournal.nettoyer("eiden123"));
    }

    @Test
    void retoursALaLigneRemplaces() {
        String resultat = AssainisseurJournal.nettoyer("admin\npirate\rtest");

        assertFalse(resultat.contains("\n"));
        assertFalse(resultat.contains("\r"));
    }

    @Test
    void valeurDe500CaracteresLimiteeA64() {
        String valeur = "a".repeat(500);

        String resultat = AssainisseurJournal.nettoyer(valeur);

        assertEquals(64, resultat.length());
    }

    @Test
    void valeurNulleRemplacee() {
        assertEquals("-", AssainisseurJournal.nettoyer(null));
    }

    @Test
    void valeurBlancheRemplacee() {
        assertEquals("-", AssainisseurJournal.nettoyer("   "));
    }

    @Test
    void fausseLigneDeJournalNeCreePasUneNouvelleLigne() {
        String fausseLigne = "admin\nAUTH_SUCCES utilisateur=pirate";

        String resultat = AssainisseurJournal.nettoyer(fausseLigne);

        assertFalse(resultat.contains("\n"));
        assertFalse(resultat.contains("\r"));
    }
}

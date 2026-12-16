
package com.hellmetz.festival.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class DetecteurForceBruteTest {

    private DetecteurForceBrute detecteur;
    private Instant debut;

    @BeforeEach
    void initialiser() {
        detecteur = new DetecteurForceBrute();
        debut = Instant.parse("2026-12-16T09:00:00Z");
    }

    @Test
    void alerteAuCinquiemeEchec() {
        String ip = "192.168.1.10";

        for (int i = 0; i < 4; i++) {
            assertFalse(detecteur.enregistrerEchec(ip, debut.plusSeconds(i)));
        }

        assertTrue(detecteur.enregistrerEchec(ip, debut.plusSeconds(4)));
    }

    @Test
    void pasDeNouvelleAlerteAuSixiemeEchec() {
        String ip = "192.168.1.10";

        for (int i = 0; i < 5; i++) {
            detecteur.enregistrerEchec(ip, debut.plusSeconds(i));
        }

        assertFalse(detecteur.enregistrerEchec(ip, debut.plusSeconds(5)));
    }

    @Test
    void pasAlertePourDesEchecsEspacesDeDeuxMinutes() {
        String ip = "192.168.1.10";

        for (int i = 0; i < 5; i++) {
            Instant instant = debut.plus(Duration.ofMinutes(i * 2));
            assertFalse(detecteur.enregistrerEchec(ip, instant));
        }
    }

    @Test
    void adressesIpCompteesSeparément() {
        String ip1 = "192.168.1.10";
        String ip2 = "192.168.1.20";

        for (int i = 0; i < 4; i++) {
            detecteur.enregistrerEchec(ip1, debut.plusSeconds(i));
        }

        assertFalse(detecteur.enregistrerEchec(ip2, debut.plusSeconds(5)));

        assertTrue(detecteur.enregistrerEchec(ip1, debut.plusSeconds(6)));
    }

    @Test
    void reinitialisationApresConnexionReussie() {
        String ip = "192.168.1.10";

        for (int i = 0; i < 4; i++) {
            detecteur.enregistrerEchec(ip, debut.plusSeconds(i));
        }

        detecteur.reinitialiser(ip);

        assertFalse(detecteur.enregistrerEchec(ip, debut.plusSeconds(5)));
    }
}

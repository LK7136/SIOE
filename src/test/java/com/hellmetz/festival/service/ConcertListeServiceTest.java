package com.hellmetz.festival.service;

import com.hellmetz.festival.concert.AlerteConcert;
import com.hellmetz.festival.concert.FiltreConcerts;
import com.hellmetz.festival.concert.JourConcerts;
import com.hellmetz.festival.concert.LigneConcert;
import com.hellmetz.festival.model.Concert;
import com.hellmetz.festival.model.Groupe;
import com.hellmetz.festival.model.Scene;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de la liste des concerts (sans base de données ni Spring) :
 * tri, alertes, filtres, pagination et regroupement par jour.
 * Les jeux d'essai reprennent des cas réels de la base de démonstration.
 */
class ConcertListeServiceTest {

    private static final int TEMPS_BALANCE = 45;
    private static final int MARGE = 30;

    private final Scene mainStage1 = scene(1L, "Main Stage 1");
    private final Scene mainStage2 = scene(2L, "Main Stage 2");
    private final Scene theAltar = scene(3L, "The Altar");

    // ---------- Alertes ----------

    @Test
    void deuxConcertsAuMemeCreneauSurLaMemeSceneSontEnConflit() {
        Concert alcest = concert(1L, mainStage1, "Alcest", "2026-11-30T15:00", "2026-11-30T15:45", "2026-11-30T09:00", "2026-11-30T09:45");
        Concert blind = concert(2L, mainStage1, "Blind Guardian", "2026-11-30T15:00", "2026-11-30T15:50", "2026-11-30T11:00", "2026-11-30T11:45");

        List<AlerteConcert> alertes = ConcertListeService.alertes(alcest, List.of(alcest, blind), TEMPS_BALANCE, MARGE);

        assertEquals(1, alertes.size());
        assertTrue(alertes.get(0).grave());
        assertTrue(alertes.get(0).message().contains("Blind Guardian"));
    }

    @Test
    void concertsSurDesScenesDifferentesNeSontPasEnConflit() {
        Concert acdc = concert(1L, theAltar, "AC/DC", "2026-11-30T15:30", "2026-11-30T16:20", "2026-11-30T14:45", "2026-11-30T15:30");
        Concert anthrax = concert(2L, mainStage2, "Anthrax", "2026-11-30T16:00", "2026-11-30T16:45", "2026-11-30T15:15", "2026-11-30T16:00");

        assertTrue(ConcertListeService.alertes(acdc, List.of(acdc, anthrax), TEMPS_BALANCE, MARGE).isEmpty());
    }

    @Test
    void unConcertTropProcheDuSuivantRespecteLaMarge() {
        // 20 min entre la fin du premier et le début du second, marge de 30 min
        Concert premier = concert(1L, mainStage1, "Alcest", "2026-11-30T15:00", "2026-11-30T15:40", "2026-11-30T14:15", "2026-11-30T15:00");
        Concert second = concert(2L, mainStage1, "Gojira", "2026-11-30T16:00", "2026-11-30T17:00", "2026-11-30T15:15", "2026-11-30T16:00");

        List<AlerteConcert> alertes = ConcertListeService.alertes(premier, List.of(premier, second), TEMPS_BALANCE, MARGE);

        assertEquals(1, alertes.size());
        assertTrue(alertes.get(0).message().startsWith("Moins de 30 min"));
    }

    @Test
    void uneBalanceDifferenteDuParametreEstSignalee() {
        Concert aerosmith = concert(1L, mainStage2, "Aerosmith", "2026-12-01T14:00", "2026-12-01T14:45", "2026-12-01T13:45", "2026-12-01T14:00");

        List<AlerteConcert> alertes = ConcertListeService.alertes(aerosmith, List.of(aerosmith), TEMPS_BALANCE, MARGE);

        assertEquals(1, alertes.size());
        assertFalse(alertes.get(0).grave());
        assertEquals("Balance de 15 min (paramètre : 45 min)", alertes.get(0).message());
    }

    @Test
    void uneBalanceLaVeilleEstSignaleeMaisPasUneBalanceJusteAvantMinuit() {
        Concert veille = concert(1L, mainStage2, null, "2026-07-03T20:00", "2026-07-03T21:00", "2026-07-02T19:15", "2026-07-02T20:00");
        Concert minuit = concert(2L, theAltar, "Mayhem", "2026-07-04T00:30", "2026-07-04T01:30", "2026-07-03T23:45", "2026-07-04T00:30");

        assertTrue(ConcertListeService.alertes(veille, List.of(veille), TEMPS_BALANCE, MARGE).stream()
                .anyMatch(a -> a.message().contains("pas le jour du concert")));
        assertTrue(ConcertListeService.alertes(minuit, List.of(minuit), TEMPS_BALANCE, MARGE).isEmpty());
    }

    @Test
    void unConcertSansGroupeAuStatutProgrammeEstIncoherent() {
        Concert c = concert(1L, theAltar, null, "2026-07-03T17:30", "2026-07-03T18:20", "2026-07-03T16:45", "2026-07-03T17:30");
        c.setStatut("Programmé");

        assertTrue(ConcertListeService.alertes(c, List.of(c), TEMPS_BALANCE, MARGE).stream()
                .anyMatch(a -> a.message().contains("sans groupe")));
    }

    // ---------- Tri, filtres, pagination, regroupement ----------

    @Test
    void lesConcertsSontTriesParDatePuisParScene() {
        Concert tard = concert(1L, mainStage2, "Anthrax", "2026-11-30T16:00", "2026-11-30T16:45", null, null);
        Concert tot = concert(2L, theAltar, "AC/DC", "2026-11-30T15:00", "2026-11-30T15:50", null, null);
        Concert totAutreScene = concert(3L, mainStage1, "Alcest", "2026-11-30T15:00", "2026-11-30T15:45", null, null);

        List<LigneConcert> lignes = ConcertListeService.construireLignes(List.of(tard, tot, totAutreScene), TEMPS_BALANCE, MARGE);

        assertEquals(List.of(totAutreScene, tot, tard), lignes.stream().map(LigneConcert::concert).toList());
        assertEquals("15h00 – 15h45", lignes.get(0).horaire());
        assertEquals("45 min", lignes.get(0).duree());
    }

    @Test
    void lesFiltresSeCombinent() {
        List<LigneConcert> lignes = ConcertListeService.construireLignes(List.of(
                concert(1L, mainStage1, "Alcest", "2026-11-30T15:00", "2026-11-30T15:45", "2026-11-30T14:15", "2026-11-30T15:00"),
                concert(2L, mainStage1, null, "2026-11-30T18:00", "2026-11-30T18:45", "2026-11-30T17:15", "2026-11-30T18:00"),
                concert(3L, theAltar, "AC/DC", "2026-11-30T15:30", "2026-11-30T16:20", "2026-11-30T14:45", "2026-11-30T15:30")
        ), TEMPS_BALANCE, MARGE);

        assertEquals(2, ConcertListeService.filtrer(lignes, new FiltreConcerts("", 1L, false, false)).size());
        assertEquals(1, ConcertListeService.filtrer(lignes, new FiltreConcerts("", 1L, true, false)).size());
        assertEquals(1, ConcertListeService.filtrer(lignes, new FiltreConcerts("ac/dc", null, false, false)).size());
        assertEquals(2, ConcertListeService.filtrer(lignes, new FiltreConcerts("main stage", null, false, false)).size());
        assertFalse(new FiltreConcerts("  ", null, false, false).estActif());
    }

    @Test
    void laPaginationSeFaitEnMemoireEtCorrigeUnePageTropGrande() {
        List<LigneConcert> lignes = ConcertListeService.construireLignes(List.of(
                concert(1L, mainStage1, "A", "2026-11-30T10:00", "2026-11-30T11:00", null, null),
                concert(2L, mainStage1, "B", "2026-11-30T12:00", "2026-11-30T13:00", null, null),
                concert(3L, mainStage1, "C", "2026-11-30T14:00", "2026-11-30T15:00", null, null)
        ), TEMPS_BALANCE, MARGE);

        Page<LigneConcert> page2 = ConcertListeService.paginer(lignes, 1, 2);
        assertEquals(1, page2.getContent().size());
        assertEquals(2, page2.getTotalPages());
        assertEquals(3, page2.getTotalElements());

        assertEquals(1, ConcertListeService.paginer(lignes, 99, 2).getNumber());
        assertEquals(0, ConcertListeService.paginer(List.of(), 0, 10).getNumber());
    }

    @Test
    void lesConcertsSontRegroupesParJour() {
        List<LigneConcert> lignes = ConcertListeService.construireLignes(List.of(
                concert(1L, mainStage1, "Alcest", "2026-11-30T15:00", "2026-11-30T15:45", null, null),
                concert(2L, mainStage2, "Aerosmith", "2026-12-01T14:00", "2026-12-01T14:45", null, null),
                concert(3L, theAltar, "AC/DC", "2026-11-30T15:30", "2026-11-30T16:20", null, null)
        ), TEMPS_BALANCE, MARGE);

        List<JourConcerts> jours = ConcertListeService.regrouperParJour(lignes);

        assertEquals(2, jours.size());
        assertEquals("Lundi 30 novembre 2026", jours.get(0).titre());
        assertEquals("2 concerts", jours.get(0).nombre());
        assertEquals("Mardi 1 décembre 2026", jours.get(1).titre());
    }

    // ---------- Jeux d'essai ----------

    private static Scene scene(Long id, String nom) {
        Scene s = new Scene();
        s.setId(id);
        s.setNom(nom);
        return s;
    }

    private static Concert concert(Long id, Scene scene, String groupe, String debut, String fin,
                                   String balanceDebut, String balanceFin) {
        Concert c = new Concert();
        c.setId(id);
        c.setScene(scene);
        if (groupe != null) {
            Groupe g = new Groupe();
            g.setNomGroupe(groupe);
            c.setGroupe(g);
        }
        c.setDateHeureDebut(LocalDateTime.parse(debut));
        c.setDateHeureFin(LocalDateTime.parse(fin));
        c.setHeureBalanceDebut(balanceDebut != null ? LocalDateTime.parse(balanceDebut) : null);
        c.setHeureBalanceFin(balanceFin != null ? LocalDateTime.parse(balanceFin) : null);
        return c;
    }
}

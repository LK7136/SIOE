package com.hellmetz.festival.service;

import com.hellmetz.festival.concert.AlerteConcert;
import com.hellmetz.festival.concert.FiltreConcerts;
import com.hellmetz.festival.concert.JourConcerts;
import com.hellmetz.festival.concert.LigneConcert;
import com.hellmetz.festival.model.Concert;
import com.hellmetz.festival.parametre.CodesParametres;
import com.hellmetz.festival.planning.FormatPlanning;
import com.hellmetz.festival.repository.ConcertRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Prépare la page « Liste des concerts » : tri par date, alertes, filtres,
 * pagination et regroupement par jour.
 *
 * Les alertes ont besoin de comparer chaque concert à TOUS les autres
 * (un conflit peut concerner un concert d'une autre page) : on charge donc
 * tous les concerts en une requête, puis on filtre et on pagine en mémoire.
 * C'est adapté à la taille d'un festival (quelques centaines de concerts au plus).
 *
 * Les méthodes de calcul sont statiques et ne dépendent pas de Spring :
 * elles sont testées directement dans ConcertListeServiceTest.
 */
@Service
@Transactional(readOnly = true)
public class ConcertListeService {

    /** Au-delà de cet écart, une balance d'un autre jour que le concert est signalée. */
    static final long ECART_BALANCE_SUSPECT_HEURES = 3;

    private final ConcertRepository concertRepository;
    private final ParametreService parametreService;

    public ConcertListeService(ConcertRepository concertRepository, ParametreService parametreService) {
        this.concertRepository = concertRepository;
        this.parametreService = parametreService;
    }

    /** Tous les concerts, triés par date puis par scène, avec leurs alertes. */
    public List<LigneConcert> lignes() {
        int tempsBalance = parametreService.getInt(CodesParametres.PROGRAMMATION_TEMPS_BALANCE, 45);
        // même valeur par défaut que ConcertService.validerChevauchement
        int marge = Math.max(0, parametreService.getInt(CodesParametres.PROGRAMMATION_TEMPS_ENTRE_CONCERTS, 0));
        return construireLignes(concertRepository.findAllAvecSceneEtGroupe(), tempsBalance, marge);
    }

    /* =====================================================================
       Calculs (statiques, sans base de données)
       ===================================================================== */

    /** Trie les concerts (date, puis scène) et calcule les alertes de chacun. */
    static List<LigneConcert> construireLignes(List<Concert> concerts, int tempsBalance, int marge) {
        List<Concert> tries = new ArrayList<>(concerts);
        tries.sort(Comparator
                .comparing(Concert::getDateHeureDebut, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ConcertListeService::nomScene, String.CASE_INSENSITIVE_ORDER));

        List<LigneConcert> lignes = new ArrayList<>();
        for (Concert c : tries) {
            lignes.add(new LigneConcert(c,
                    FormatPlanning.horaires(c.getDateHeureDebut(), c.getDateHeureFin()),
                    dureeConcert(c),
                    texteBalance(c),
                    alertes(c, tries, tempsBalance, marge)));
        }
        return lignes;
    }

    /** Toutes les anomalies d'un concert, la plus grave en premier. */
    static List<AlerteConcert> alertes(Concert c, List<Concert> tous, int tempsBalance, int marge) {
        List<AlerteConcert> alertes = new ArrayList<>();
        LocalDateTime debut = c.getDateHeureDebut();
        LocalDateTime fin = c.getDateHeureFin();

        if (debut == null || fin == null) {
            alertes.add(new AlerteConcert("Horaires du concert incomplets", false));
            return alertes;
        }

        // 1. Conflits de créneau : même règle que ConcertService.validerChevauchement
        //    (occupation de la scène = balance + concert, élargie de la marge entre concerts)
        if (c.getScene() != null && c.getScene().getId() != null) {
            LocalDateTime occupationDebut = debutOccupation(c).minusMinutes(marge);
            LocalDateTime occupationFin = fin.plusMinutes(marge);
            for (Concert autre : tous) {
                if (autre == c || (c.getId() != null && c.getId().equals(autre.getId()))) continue;
                if (autre.getScene() == null || !Objects.equals(autre.getScene().getId(), c.getScene().getId())) continue;
                if (autre.getDateHeureDebut() == null || autre.getDateHeureFin() == null) continue;
                if (autre.getDateHeureDebut().isBefore(occupationFin) && autre.getDateHeureFin().isAfter(occupationDebut)) {
                    boolean memeCreneau = autre.getDateHeureDebut().isBefore(fin) && autre.getDateHeureFin().isAfter(debut);
                    String qui = autre.getGroupe() != null
                            ? "de " + autre.getGroupe().getNomGroupe()
                            : "sans groupe";
                    String quand = " (" + FormatPlanning.horaires(autre.getDateHeureDebut(), autre.getDateHeureFin()) + ")";
                    alertes.add(new AlerteConcert(memeCreneau
                            ? "Même créneau que le concert " + qui + quand
                            : "Moins de " + marge + " min avec le concert " + qui + quand, true));
                }
            }
        }

        // 2. Balance
        LocalDateTime balanceDebut = c.getHeureBalanceDebut();
        LocalDateTime balanceFin = c.getHeureBalanceFin();
        if (balanceDebut == null || balanceFin == null) {
            alertes.add(new AlerteConcert("Pas de balance prévue", false));
        } else {
            long minutes = Duration.between(balanceDebut, balanceFin).toMinutes();
            if (minutes > 0 && minutes != tempsBalance) {
                alertes.add(new AlerteConcert("Balance de " + FormatPlanning.duree(minutes)
                        + " (paramètre : " + FormatPlanning.duree(tempsBalance) + ")", false));
            }
            boolean autreJour = !balanceDebut.toLocalDate().equals(debut.toLocalDate());
            if (autreJour && Duration.between(balanceFin, debut).toHours() >= ECART_BALANCE_SUSPECT_HEURES) {
                alertes.add(new AlerteConcert("Balance le " + FormatPlanning.dateCourte(balanceDebut.toLocalDate())
                        + ", pas le jour du concert", false));
            }
        }

        // 3. Statut incohérent : « Programmé » alors qu'aucun groupe n'est attribué
        if (c.getGroupe() == null && c.getStatut() != null && c.getStatut().equalsIgnoreCase("Programmé")) {
            alertes.add(new AlerteConcert("Statut « Programmé » sans groupe", false));
        }
        return alertes;
    }

    /** Garde les lignes qui respectent tous les filtres actifs. */
    public static List<LigneConcert> filtrer(List<LigneConcert> lignes, FiltreConcerts filtre) {
        String recherche = filtre.recherche() == null ? "" : filtre.recherche().trim().toLowerCase(Locale.FRENCH);
        return lignes.stream()
                .filter(l -> recherche.isEmpty() || texteRecherche(l.concert()).contains(recherche))
                .filter(l -> filtre.sceneId() == null
                        || (l.concert().getScene() != null && filtre.sceneId().equals(l.concert().getScene().getId())))
                .filter(l -> !filtre.sansGroupe() || l.concert().getGroupe() == null)
                .filter(l -> !filtre.avecAlerte() || l.aAlerte())
                .toList();
    }

    /** Découpe la liste en pages (page hors limites → dernière page). */
    public static Page<LigneConcert> paginer(List<LigneConcert> lignes, int page, int taille) {
        int parPage = Math.max(1, taille);
        int nbPages = Math.max(1, (lignes.size() + parPage - 1) / parPage);
        int numero = Math.min(Math.max(0, page), nbPages - 1);
        int de = Math.min(numero * parPage, lignes.size());
        int a = Math.min(de + parPage, lignes.size());
        return new PageImpl<>(lignes.subList(de, a), PageRequest.of(numero, parPage), lignes.size());
    }

    /** Regroupe des lignes déjà triées par jour de début de concert. */
    public static List<JourConcerts> regrouperParJour(List<LigneConcert> lignes) {
        Map<LocalDate, List<LigneConcert>> parJour = new LinkedHashMap<>();
        List<LigneConcert> sansDate = new ArrayList<>();
        for (LigneConcert l : lignes) {
            LocalDateTime debut = l.concert().getDateHeureDebut();
            if (debut == null) {
                sansDate.add(l);
            } else {
                parJour.computeIfAbsent(debut.toLocalDate(), j -> new ArrayList<>()).add(l);
            }
        }
        List<JourConcerts> jours = new ArrayList<>();
        parJour.forEach((jour, liste) -> jours.add(new JourConcerts(FormatPlanning.date(jour), liste)));
        if (!sansDate.isEmpty()) {
            jours.add(new JourConcerts("Date non renseignée", sansDate));
        }
        return jours;
    }

    /* ---------- petites aides ---------- */

    private static LocalDateTime debutOccupation(Concert c) {
        LocalDateTime balance = c.getHeureBalanceDebut();
        return (balance != null && balance.isBefore(c.getDateHeureDebut())) ? balance : c.getDateHeureDebut();
    }

    private static String nomScene(Concert c) {
        return c.getScene() != null && c.getScene().getNom() != null ? c.getScene().getNom() : "";
    }

    private static String texteRecherche(Concert c) {
        String groupe = c.getGroupe() != null && c.getGroupe().getNomGroupe() != null ? c.getGroupe().getNomGroupe() : "";
        return (groupe + " " + nomScene(c)).toLowerCase(Locale.FRENCH);
    }

    private static String dureeConcert(Concert c) {
        if (c.getDateHeureDebut() == null || c.getDateHeureFin() == null) return "";
        long minutes = Duration.between(c.getDateHeureDebut(), c.getDateHeureFin()).toMinutes();
        return minutes > 0 ? FormatPlanning.duree(minutes) : "";
    }

    /** « 09h00 – 09h45 », ou « jeu. 2 juil. 14h00 – 15h30 » si la balance n'est pas le jour du concert. */
    private static String texteBalance(Concert c) {
        if (c.getHeureBalanceDebut() == null || c.getHeureBalanceFin() == null) return "";
        String horaires = FormatPlanning.horaires(c.getHeureBalanceDebut(), c.getHeureBalanceFin());
        boolean memeJour = c.getDateHeureDebut() != null
                && c.getHeureBalanceDebut().toLocalDate().equals(c.getDateHeureDebut().toLocalDate());
        return memeJour ? horaires : FormatPlanning.dateCourte(c.getHeureBalanceDebut().toLocalDate()) + " " + horaires;
    }
}

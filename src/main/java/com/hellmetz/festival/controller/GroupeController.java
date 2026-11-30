package com.hellmetz.festival.controller;

import com.hellmetz.festival.model.Concert;
import com.hellmetz.festival.model.Groupe;
import com.hellmetz.festival.model.Style;
import com.hellmetz.festival.repository.StyleRepository;
import com.hellmetz.festival.service.ConcertService;
import com.hellmetz.festival.service.GroupeService;
import com.hellmetz.festival.service.ArtisteService;
import com.hellmetz.festival.service.StyleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;

@Controller
@RequestMapping("/groupes")
public class GroupeController {

    @Autowired
    private GroupeService groupeService;
    @Autowired
    private ArtisteService artisteService;
    @Autowired
    private ConcertService concertService;
    @Autowired
    private StyleService styleService;
    @Autowired
    private StyleRepository styleRepository;

    @GetMapping("/liste")
    public String listGroupes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") String taille,
            Model model) {

        boolean tout = "tout".equalsIgnoreCase(taille);
        Page<Groupe> pageGroupes = tout
                ? groupeService.findTout()
                : groupeService.findPage(page, parseTaille(taille));

        model.addAttribute("groupes", pageGroupes.getContent());
        model.addAttribute("page", pageGroupes);
        model.addAttribute("taille", taille);
        model.addAttribute("pageTitle", "Groupes");
        model.addAttribute("activeMenu", "groupes");
        return "groupe/list";
    }

    private int parseTaille(String taille) {
        try {
            int t = Integer.parseInt(taille);
            return t > 0 ? t : 10;
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    @GetMapping("/ajouter")
    public String edit(@RequestParam(required = false) Long id,
                       @RequestParam(defaultValue = "0") int concertPage,
                       @RequestParam(defaultValue = "10") String concertTaille,
                       Model model) {

        boolean tout = "tout".equalsIgnoreCase(concertTaille);

        List<Style> tousLesStyles = styleService.findAll();
        model.addAttribute("tousLesStyles", tousLesStyles);

        if (id != null) {
            Groupe groupe = groupeService.findByIdWithStyles(id);
            model.addAttribute("groupe", groupe);
            model.addAttribute("pageTitle", "Modifier le groupe");
            model.addAttribute("artistes", artisteService.findByGroupeId(id));

            Page<Concert> pageConcerts = tout
                    ? concertService.findDisponiblesOuAnnulesOuGroupeTout(id)
                    : concertService.findDisponiblesOuAnnulesOuGroupe(id, concertPage, parseTaille(concertTaille));

            model.addAttribute("concertsDispo", pageConcerts.getContent());
            model.addAttribute("pageConcerts", pageConcerts);
            model.addAttribute("concertTaille", concertTaille);

        } else {
            model.addAttribute("groupe", new Groupe());
            model.addAttribute("pageTitle", "Nouveau groupe");
            model.addAttribute("artistes", java.util.Collections.emptyList());

            Page<Concert> pageConcerts = tout
                    ? concertService.findDisponiblesOuAnnulesTout()
                    : concertService.findDisponiblesOuAnnules(concertPage, parseTaille(concertTaille));

            model.addAttribute("concertsDispo", pageConcerts.getContent());
            model.addAttribute("pageConcerts", pageConcerts);
            model.addAttribute("concertTaille", concertTaille);
        }
        return "groupe/edit";
    }

    @PostMapping("/{groupeId}/concerts")
    public String saveConcerts(@PathVariable Long groupeId,
                               @RequestParam(required = false) List<Long> concertIds,
                               @RequestParam(required = false) List<Long> visibleConcertIds) {

        // si aucune case n'est cochée on initialise une liste vide
        // pour éviter les NullPointerException
        if (concertIds == null) {
            concertIds = java.util.Collections.emptyList();
        }

        //on execute que s'il y a des concerts affichés
        if (visibleConcertIds != null) {

            Groupe groupe = groupeService.findById(groupeId);

            for (int i = 0; i < visibleConcertIds.size(); i++) {

                Long idConcert = visibleConcertIds.get(i);
                Concert concert = concertService.findById(idConcert);

                //si on coche un/plusieur concert pour le grp = programé
                if (concertIds.contains(idConcert)) {
                    concert.setGroupe(groupe);
                    concert.setStatut("Programmé");
                }

                //si on décochée un/plusieur concert appartenant au grp = annulé
                else {
                    // On vérifie si ce concert appartenait bien à ce groupe avant de lui retirer
                    if (concert.getGroupe() != null && concert.getGroupe().getId().equals(groupeId)) {
                        concert.setGroupe(null);
                        concert.setStatut("Annulé");
                    }
                }

                concertService.save(concert);
            }
        }

        return "redirect:/groupes/ajouter?id=" + groupeId + "&tab=concerts";
    }





    @PostMapping("/edit")
    public String save(@ModelAttribute Groupe groupe,
                       @RequestParam(value = "stylesId", required = false) List<Long> stylesId,
                       @RequestParam(required = false) MultipartFile urlLogoGroupe,
                       @RequestParam(required = false) String supprimerPhoto) {

        Groupe cible;
        if (groupe.getId() != null) {
            cible = groupeService.findById(groupe.getId());
            cible.setNomGroupe(groupe.getNomGroupe());
            cible.setDescription(groupe.getDescription());
            cible.setActif(groupe.getActif());
            cible.setAnneeCreation(groupe.getAnneeCreation());
            cible.setVilleOrigine(groupe.getVilleOrigine());
            cible.setPaysOrigine(groupe.getPaysOrigine());
            cible.setSiteWeb(groupe.getSiteWeb());
            cible.setUrlFacebook(groupe.getUrlFacebook());
            cible.setUrlInstagram(groupe.getUrlInstagram());
            cible.setUrlYoutube(groupe.getUrlYoutube());
            cible.setUrlSpotify(groupe.getUrlSpotify());
            cible.setEmailContact(groupe.getEmailContact());
            cible.setTelephoneContact(groupe.getTelephoneContact());
            cible.setUrlFicheTechnique(groupe.getUrlFicheTechnique());
        } else {
            cible = groupe;
        }

        if ("true".equals(supprimerPhoto)) {
            groupeService.supprimerLogo(cible);
        } else {
            groupeService.enregistrerLogo(cible, urlLogoGroupe);
        }

        if (cible.getStylesDuGroupe() != null) {
            cible.getStylesDuGroupe().clear();
        } else {
            cible.setStylesDuGroupe(new HashSet<>());
        }

        if (stylesId != null) {
            for (Long idStyle : stylesId) {
                Style style = styleRepository.findById(idStyle)
                        .orElseThrow(() -> new IllegalArgumentException("Style introuvable : " + idStyle));
                cible.addStyles(style);
            }
        }

        groupeService.save(cible);
        return "redirect:/groupes/liste";
    }

    @GetMapping("/logo/{id}")
    public ResponseEntity<Resource> voirLogo(@PathVariable Long id) {
        try {
            return repondreLogo(groupeService.findById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/uploads/{nomFichier:.+}")
    public ResponseEntity<Resource> voirLogoParNom(@PathVariable String nomFichier) {
        Groupe groupe = groupeService.findAll().stream()
                .filter(g -> nomFichier.equals(g.getUrlLogo()))
                .findFirst()
                .orElse(null);
        return repondreLogo(groupe);
    }

    private ResponseEntity<Resource> repondreLogo(Groupe groupe) {
        if (groupe == null || !groupe.hasLogo()) {
            return ResponseEntity.notFound().build();
        }
        String contentType = groupe.getLogoContentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        String fileName = groupe.getUrlLogo() != null ? groupe.getUrlLogo() : "logo";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
                .contentLength(groupe.getContenuLogo().length)
                .body(new ByteArrayResource(groupe.getContenuLogo()));
    }

    @GetMapping("/delete/{id}")
    public String delete(@PathVariable Long id) {
        groupeService.deleteById(id);
        return "redirect:/groupes/liste";
    }
}
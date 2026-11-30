package com.hellmetz.festival.controller;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.hellmetz.festival.model.Permission;
import com.hellmetz.festival.model.Role;
import com.hellmetz.festival.model.Utilisateur;
import com.hellmetz.festival.service.PermissionService;
import com.hellmetz.festival.service.RoleService;
import com.hellmetz.festival.service.UtilisateurDetailService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Controller
public class UtilisateurController {

    @Autowired
    private UtilisateurDetailService utilisateurDetailService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private PermissionService permissionService;




    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String success,
                            HttpServletRequest request,
                            Model model) {

        if ("created".equals(success)) {
            model.addAttribute("erreur", "Le compte a été créé avec succès !");
        }

        // chercher l'erreur d'authentification cachée en session par Spring Security
        Object exceptionEnSession = request.getSession().getAttribute("SPRING_SECURITY_LAST_EXCEPTION");

        if (exceptionEnSession != null) {
            // erreur de saisie (Identifiant ou mot de passe incorrect)
            if (exceptionEnSession instanceof BadCredentialsException) {
                model.addAttribute("typeErreur", "SaisieIncorrecte");
            }
            // la VM ou serveur ne répond pas
            // (Spring lève souvent une InternalAuthenticationServiceException dans ce cas)
            else if (exceptionEnSession instanceof InternalAuthenticationServiceException) {
                model.addAttribute("typeErreur", "ServIndisponible");
            }
            // autre erreur au cas où
            else {
                model.addAttribute("typeErreur", "Erreur");
            }
        }

        return "login";
    }


    @GetMapping("/register")
    public String registerForm(Model model) {
        Utilisateur nouvelUtilisateur = new Utilisateur();
        model.addAttribute("utilisateur", nouvelUtilisateur);

        alimenterPermissions(model, nouvelUtilisateur);

        return "register";
    }


    @PostMapping("/register")
    public String register(@ModelAttribute Utilisateur utilisateur,
                           @RequestParam Long idRole,
                           @RequestParam(required = false) List<Long> idsPermissions,
                           Model model) {

        Role roleChoisi = roleService.findByIdAvecPermissions(idRole);

        if (roleChoisi == null) {
            model.addAttribute("erreur", "Rôle invalide.");
            alimenterPermissions(model, utilisateur);
            return "register";
        }

        utilisateur.setRoles(new java.util.ArrayList<>(List.of(roleChoisi)));
        utilisateur.setPermissions(chargerPermissions(idsPermissions));

        try {
            utilisateurDetailService.creerUtilisateur(utilisateur);
            return "redirect:/login?success=created";
        } catch (Exception e) {
            model.addAttribute("erreur", "Erreur : " + e.getMessage());
            alimenterPermissions(model, utilisateur);
            return "register";
        }
    }


    @GetMapping("/festival/utilisateurs/liste")
    public String liste(Model model) {
        model.addAttribute("utilisateurs", utilisateurDetailService.findAll());
        model.addAttribute("activeMenu", "utilisateurs");
        return "utilisateur/list";
    }


    @GetMapping("/festival/utilisateurs/ajouter")
    public String edit(@RequestParam(required = false) Long id, Model model) {
        Utilisateur utilisateurExistant;

        if (id != null) {
            utilisateurExistant = utilisateurDetailService.findById(id);
            model.addAttribute("pageTitle", "Modifier l'utilisateur");
        } else {
            utilisateurExistant = new Utilisateur();
            model.addAttribute("pageTitle", "Nouvel utilisateur");
        }
        model.addAttribute("utilisateur", utilisateurExistant);

        alimenterPermissions(model, utilisateurExistant);

        return "utilisateur/edit";
    }

    @PostMapping("/festival/utilisateurs/edit")
    public String save(@ModelAttribute Utilisateur utilisateur,
                       @RequestParam Long idRole,
                       @RequestParam(required = false) List<Long> idsPermissions,
                       @RequestParam(required = false) Boolean actif,
                       RedirectAttributes redirectAttributes) {
        Role role = roleService.findByIdAvecPermissions(idRole);
        if (role == null) {
            redirectAttributes.addFlashAttribute("erreur", "Rôle invalide.");
            return utilisateur.getId() != null
                    ? "redirect:/festival/utilisateurs/ajouter?id=" + utilisateur.getId()
                    : "redirect:/festival/utilisateurs/ajouter";
        }

        utilisateur.setRoles(new java.util.ArrayList<>(List.of(role)));
        // seules les cases NON verrouillees (individuelles) sont envoyees par le formulaire
        utilisateur.setPermissions(chargerPermissions(idsPermissions));

        if (utilisateur.getId() != null) {
            utilisateur.setActif(actif != null && actif);
            utilisateurDetailService.modifierUtilisateur(utilisateur);
            redirectAttributes.addFlashAttribute("message", "Utilisateur modifié avec succès.");
        } else {
            // Création
            utilisateurDetailService.creerUtilisateur(utilisateur);
            redirectAttributes.addFlashAttribute("message", "Utilisateur créé avec succès.");
        }
        return "redirect:/festival/utilisateurs/liste";
    }

    @GetMapping("/festival/utilisateurs/delete/{id}")
    public String delete(@PathVariable Long id) {
        utilisateurDetailService.deleteById(id);
        return "redirect:/festival/utilisateurs/liste";
    }

    private Set<Permission> chargerPermissions(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(permissionService.findAllById(ids));
    }

    private void alimenterPermissions(Model model, Utilisateur utilisateur){
        List<Role> roles = roleService.findAllAvecPermissions();
        Map<Long, List<Long>> permissionsParRole = new HashMap<>();

        for (Role role : roles) {
            List<Long> ids = role.getPermissions().stream()
                    .map(Permission::getIdPermission)
                    .collect(Collectors.toList());
            permissionsParRole.put(role.getIdRole(), ids);
        }

        model.addAttribute("permissions", permissionService.findAll());
        model.addAttribute("roles", roles);
        model.addAttribute("permissionsParRole", permissionsParRole);

        List<Long> utilisateurPermissionsIds = new java.util.ArrayList<>();

        if (utilisateur != null && utilisateur.getRoles() != null){
            for (Role roleUtilisateur : utilisateur.getRoles()) {
                List<Long> ids = permissionsParRole.get(roleUtilisateur.getIdRole());
                if (ids != null) {
                    for (Long id : ids) {
                        if (!utilisateurPermissionsIds.contains(id)) {
                            utilisateurPermissionsIds.add(id);
                        }
                    }
                }
            }
        }
        // + permissions individuelles : on affiche exactement les permissions effectives
        if (utilisateur != null && utilisateur.getPermissions() != null) {
            for (Permission p : utilisateur.getPermissions()) {
                if (!utilisateurPermissionsIds.contains(p.getIdPermission())) {
                    utilisateurPermissionsIds.add(p.getIdPermission());
                }
            }
        }
        model.addAttribute("utilisateurPermissionsIds", utilisateurPermissionsIds);
    }



}


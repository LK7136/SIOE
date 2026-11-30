package com.hellmetz.festival.service;

import com.hellmetz.festival.model.Permission;
import com.hellmetz.festival.model.Role;
import com.hellmetz.festival.model.Utilisateur;
import com.hellmetz.festival.repository.UtilisateurRepository;
import com.hellmetz.festival.security.UtilisateurDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service de gestion des utilisateurs.
 * Implemente UserDetailsService pour brancher l'authentification Spring Security
 * sur la table "utilisateur".
 */

@Service
@Transactional
public class UtilisateurDetailService implements UserDetailsService {

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * Appele par Spring Security lors de la connexion.
     * Charge l'utilisateur et l'emballe dans un UtilisateurDetails.
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifiant) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findByIdentifiant(identifiant)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Utilisateur introuvable : " + identifiant));
        initialiserPermissions(utilisateur);
        return new UtilisateurDetails(utilisateur);
    }

    @Transactional(readOnly = true)
    public List<Utilisateur> findAll() {
        return utilisateurRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Utilisateur findById(Long id) {
        Utilisateur utilisateur = utilisateurRepository.findById(id).orElse(null);
        if (utilisateur != null) {
            initialiserPermissions(utilisateur);
        }
        return utilisateur;
    }

    /** Charge (LAZY) les permissions des roles tant que la transaction est ouverte. */
    private void initialiserPermissions(Utilisateur utilisateur) {
        if (utilisateur.getRoles() != null) {
            utilisateur.getRoles().forEach(r -> {
                if (r.getPermissions() != null) r.getPermissions().size();
            });
        }
        if (utilisateur.getPermissions() != null) {
            utilisateur.getPermissions().size();
        }
    }

    /**
     * Ne garde que les permissions reellement "individuelles" : celles deja portees par
     * un des roles sont retirees, sinon elles resteraient figees sur l'utilisateur apres
     * un changement de role.
     */
    private Set<Permission> sansPermissionsDesRoles(Collection<Permission> demandees, List<Role> roles) {
        Set<Permission> resultat = new LinkedHashSet<>();
        if (demandees != null) {
            resultat.addAll(demandees);
        }
        if (roles != null) {
            roles.forEach(r -> {
                if (r.getPermissions() != null) resultat.removeAll(r.getPermissions());
            });
        }
        return resultat;
    }

    /** Cree un nouvel utilisateur avec mot de passe encode. */
    public void creerUtilisateur(Utilisateur utilisateur) {
        utilisateur.setPermissions(sansPermissionsDesRoles(utilisateur.getPermissions(), utilisateur.getRoles()));
        utilisateur.setMotDePasse(passwordEncoder.encode(utilisateur.getMotDePasse()));
        utilisateur.setActif(true);
        utilisateur.setDateCreation(new Date());
        utilisateurRepository.save(utilisateur);
    }


    /** Modifie un utilisateur existant si mot de passe vide aloors on garde l'ancien */
    public void modifierUtilisateur(Utilisateur utilisateur) {
        Utilisateur existing = utilisateurRepository.findById(utilisateur.getId()).orElse(null);
        if (existing == null) {
            return;
        }

        existing.setNom(utilisateur.getNom());
        existing.setPrenom(utilisateur.getPrenom());
        existing.setEmail(utilisateur.getEmail());
        existing.setIdentifiant(utilisateur.getIdentifiant());
        existing.setActif(utilisateur.getActif());

        if (existing.getRoles() == null) {
            existing.setRoles(new java.util.ArrayList<>());
        }
        existing.getRoles().clear();
        if (utilisateur.getRoles() != null) {
            existing.getRoles().addAll(utilisateur.getRoles());
        }

        // permissions individuelles : remplacees par celles du formulaire, hors permissions du role
        if (existing.getPermissions() == null) {
            existing.setPermissions(new LinkedHashSet<>());
        }
        existing.getPermissions().clear();
        existing.getPermissions().addAll(
                sansPermissionsDesRoles(utilisateur.getPermissions(), utilisateur.getRoles()));

        // mot de passe  seulement s'il a ete saisi et toujours encode
        if (utilisateur.getMotDePasse() != null && !utilisateur.getMotDePasse().isBlank()) {
            existing.setMotDePasse(passwordEncoder.encode(utilisateur.getMotDePasse()));
        }

        // dateCreation n'est pas recopiee  elle n'est jamais ecrasee
        utilisateurRepository.save(existing);
    }

    public void save(Utilisateur utilisateur) {
        utilisateurRepository.save(utilisateur);
    }

    public void deleteById(Long id) {
        utilisateurRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public boolean isAdmin(Utilisateur utilisateur) {
        if (utilisateur.getRoles() == null) return false;
        return utilisateur.getRoles().stream()
                .anyMatch(role -> "ADMIN".equals(role.getCodeRole()));
    }

    @Transactional(readOnly = true)
    public List<String> getCodesRoles(Utilisateur utilisateur) {
        return utilisateur.getRoles().stream()
                .map(role -> role.getCodeRole())
                .collect(Collectors.toList());
    }
}

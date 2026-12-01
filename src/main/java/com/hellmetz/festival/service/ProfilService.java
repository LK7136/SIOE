package com.hellmetz.festival.service;

import com.hellmetz.festival.model.Utilisateur;
import com.hellmetz.festival.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.regex.Pattern;

@Service
public class ProfilService {

    private static final String UTILISATEUR_IMAGE_DIR = "utilisateur_image";
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final UtilisateurRepository utilisateurRepository;
    private final StorageService storageService;
    private final PasswordEncoder passwordEncoder;

    public ProfilService(UtilisateurRepository utilisateurRepository,
                         StorageService storageService,
                         PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.storageService = storageService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Utilisateur getByIdentifiant(String identifiant) {
        return utilisateurRepository.findByIdentifiant(identifiant)
                .orElseThrow(() -> new IllegalStateException("Utilisateur authentifié introuvable : " + identifiant));
    }

    @Transactional
    public void mettreAJourProfil(String identifiant,
                                  String email,
                                  String nouveauMotDePasse,
                                  String confirmationMotDePasse,
                                  MultipartFile photoFile) {
        Utilisateur utilisateur = getByIdentifiant(identifiant);

        // 1. Validation et mise à jour de l'adresse e-mail uniquement
        String emailNettoye = (email != null) ? email.trim() : "";
        if (emailNettoye.isEmpty()) {
            throw new IllegalArgumentException("L'adresse e-mail est obligatoire.");
        }
        if (!EMAIL_PATTERN.matcher(emailNettoye).matches()) {
            throw new IllegalArgumentException("Le format de l'adresse e-mail est invalide.");
        }
        if (utilisateurRepository.existsByEmailIgnoreCaseAndIdNot(emailNettoye, utilisateur.getId())) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée par un autre compte.");
        }
        utilisateur.setEmail(emailNettoye);

        // 2. Mise à jour facultative du mot de passe
        if (nouveauMotDePasse != null && !nouveauMotDePasse.isBlank()) {
            if (nouveauMotDePasse.length() < 8) {
                throw new IllegalArgumentException("Le nouveau mot de passe doit contenir au moins 8 caractères.");
            }
            if (!nouveauMotDePasse.equals(confirmationMotDePasse)) {
                throw new IllegalArgumentException("La confirmation du mot de passe ne correspond pas.");
            }
            utilisateur.setMotDePasse(passwordEncoder.encode(nouveauMotDePasse));
        }

        // 3. Mise à jour facultative de la photo de profil
        if (photoFile != null && !photoFile.isEmpty()) {
            String anciennePhoto = utilisateur.getPhotoProfil();
            String nouvellePhoto = storageService.storeUtilisateurImage(photoFile);
            utilisateur.setPhotoProfil(nouvellePhoto);
            // Nettoie l'ancienne photo binaire issue de "Utilisateurs" pour éviter les doublons
            utilisateur.setUrlPhoto(null);
            utilisateur.setContenuPhoto(null);
            utilisateur.setPhotoContentType(null);
            if (anciennePhoto != null && !anciennePhoto.isBlank()) {
                storageService.delete(anciennePhoto, UTILISATEUR_IMAGE_DIR);
            }
        }



        utilisateurRepository.save(utilisateur);
    }

    @Transactional
    public void supprimerPhotoProfil(String identifiant) {
        Utilisateur utilisateur = getByIdentifiant(identifiant);
        if (utilisateur.getPhotoProfil() != null && !utilisateur.getPhotoProfil().isBlank()) {
            storageService.delete(utilisateur.getPhotoProfil(), UTILISATEUR_IMAGE_DIR);
            utilisateur.setPhotoProfil(null);
        }
        utilisateur.setUrlPhoto(null);
        utilisateur.setContenuPhoto(null);
        utilisateur.setPhotoContentType(null);
        utilisateurRepository.save(utilisateur);
    }
}
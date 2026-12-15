package com.hellmetz.festival.service;

import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.QrGenerator;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import org.springframework.stereotype.Service;

import static dev.samstevens.totp.util.Utils.getDataUriForImage;

/**
 * Double authentification TOTP (Google Authenticator, Microsoft Authenticator...).
 * Le serveur et le téléphone calculent le même code à 6 chiffres toutes les 30 secondes
 * à partir d'une clé secrète partagée (le QR code) et de l'heure.
 */
@Service
public class TotpService {

    /** Crée une nouvelle clé secrète (à enregistrer dans utilisateur.secret_totp). */
    public String genererSecret() {
        return new DefaultSecretGenerator().generate();
    }

    /**
     * Fabrique l'image du QR code à scanner avec Google Authenticator.
     * @return l'image au format "data:image/png;base64,..." à mettre dans un <img src="...">
     */
    public String genererQrCode(String identifiant, String nomApplication, String secret) {
        QrData data = new QrData.Builder()
                .label(identifiant)
                .secret(secret)
                .issuer(nomApplication)
                .algorithm(HashingAlgorithm.SHA1) // SHA1, 6 chiffres, 30 s : réglages de Google Authenticator
                .digits(6)
                .period(30)
                .build();

        QrGenerator generateur = new ZxingPngQrGenerator();
        try {
            byte[] image = generateur.generate(data);
            return getDataUriForImage(image, generateur.getImageMimeType());
        } catch (QrGenerationException e) {
            return null;
        }
    }

    /** Vérifie le code à 6 chiffres tapé par l'utilisateur (tolère 30 s de décalage d'horloge). */
    public boolean codeValide(String secret, String code) {
        if (secret == null || code == null) {
            return false;
        }
        String codeNettoye = code.replace(" ", "").trim();
        if (!codeNettoye.matches("\\d{6}")) {
            return false;
        }
        CodeVerifier verificateur = new DefaultCodeVerifier(new DefaultCodeGenerator(), new SystemTimeProvider());
        return verificateur.isValidCode(secret, codeNettoye);
    }
}

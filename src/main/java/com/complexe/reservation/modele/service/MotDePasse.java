package com.complexe.reservation.modele.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hachage des mots de passe avec PBKDF2 (inclus dans le JDK, aucune dépendance).
 * Format stocké : {@code pbkdf2$iterations$sel$hash} (sel et hash en Base64).
 */
public final class MotDePasse {

    private static final String ALGORITHME = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 120_000;
    private static final int TAILLE_SEL = 16;
    private static final int TAILLE_CLE_BITS = 256;
    private static final SecureRandom ALEA = new SecureRandom();

    private MotDePasse() {
    }

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[TAILLE_SEL];
        ALEA.nextBytes(sel);
        byte[] hash = deriver(motDePasse, sel, ITERATIONS);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERATIONS + "$" + b64.encodeToString(sel) + "$" + b64.encodeToString(hash);
    }

    public static boolean verifier(String motDePasse, String stocke) {
        if (motDePasse == null || stocke == null) {
            return false;
        }
        String[] parties = stocke.split("\\$");
        if (parties.length != 4 || !parties[0].equals("pbkdf2")) {
            return false;
        }
        Base64.Decoder b64 = Base64.getDecoder();
        byte[] sel = b64.decode(parties[2]);
        byte[] attendu = b64.decode(parties[3]);
        byte[] calcule = deriver(motDePasse, sel, Integer.parseInt(parties[1]));
        return MessageDigest.isEqual(attendu, calcule);
    }

    private static byte[] deriver(String motDePasse, byte[] sel, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), sel, iterations, TAILLE_CLE_BITS);
            return SecretKeyFactory.getInstance(ALGORITHME).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Hachage du mot de passe impossible", e);
        }
    }
}

package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Utilisateur;

/** Le client et le gérant s'authentifient avant toute action qui modifie des données. */
final class Autorisation {

    private Autorisation() {
    }

    static void exigerConnecte(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new RegleMetierException("UC02", "Connectez-vous pour effectuer cette action");
        }
    }

    static void exigerGerant(Utilisateur utilisateur) {
        exigerConnecte(utilisateur);
        if (!utilisateur.estGerant()) {
            throw new RegleMetierException("UC02", "Action réservée au gérant");
        }
    }
}

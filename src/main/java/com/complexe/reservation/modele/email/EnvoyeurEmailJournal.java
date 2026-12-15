package com.complexe.reservation.modele.email;

/** Utilisé quand aucun serveur SMTP n'est configuré : l'e-mail est seulement écrit dans les logs. */
public class EnvoyeurEmailJournal implements EnvoyeurEmail {

    private static final System.Logger LOG = System.getLogger(EnvoyeurEmailJournal.class.getName());

    @Override
    public void envoyer(String destinataire, String sujet, String corps) {
        LOG.log(System.Logger.Level.INFO, "[e-mail non envoyé, SMTP non configuré] à " + destinataire + " : " + sujet);
    }
}

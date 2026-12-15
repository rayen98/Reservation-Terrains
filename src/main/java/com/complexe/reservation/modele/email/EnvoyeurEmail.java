package com.complexe.reservation.modele.email;

/** Canal d'envoi d'e-mails (SMTP réel, ou simple journal quand rien n'est configuré). */
@FunctionalInterface
public interface EnvoyeurEmail {

    void envoyer(String destinataire, String sujet, String corps);
}

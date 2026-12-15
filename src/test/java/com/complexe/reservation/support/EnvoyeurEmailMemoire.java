package com.complexe.reservation.support;

import com.complexe.reservation.modele.email.EnvoyeurEmail;
import java.util.ArrayList;
import java.util.List;

/** Enregistre les e-mails au lieu de les envoyer. */
public class EnvoyeurEmailMemoire implements EnvoyeurEmail {

    public record Email(String destinataire, String sujet, String corps) {
    }

    private final List<Email> envoyes = new ArrayList<>();

    @Override
    public void envoyer(String destinataire, String sujet, String corps) {
        envoyes.add(new Email(destinataire, sujet, corps));
    }

    public List<Email> envoyes() {
        return envoyes;
    }

    public List<Email> pour(String destinataire) {
        return envoyes.stream().filter(e -> e.destinataire().equals(destinataire)).toList();
    }
}

package com.complexe.reservation.modele.email;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Envoi réel d'e-mails par SMTP (Jakarta Mail).
 * Configuration dans le fichier {@code email.properties} du dossier courant (non versionné),
 * voir {@code email.properties.exemple}.
 * <p>
 * Les e-mails partent en arrière-plan, un par un : l'écran ne se fige pas pendant l'envoi,
 * et un échec (serveur injoignable, adresse refusée) est seulement noté dans le journal.
 * <p>
 * Si {@code smtp.redirigerVers} est renseigné, tous les e-mails vont à cette adresse
 * (le vrai destinataire est rappelé dans l'objet) : pratique pour tester avec des comptes fictifs.
 */
public class SmtpEnvoyeurEmail implements EnvoyeurEmail {

    private static final System.Logger LOG = System.getLogger(SmtpEnvoyeurEmail.class.getName());

    private final Session session;
    private final String expediteur;
    private final String redirigerVers;
    private final ExecutorService envois = Executors.newSingleThreadExecutor(tache -> {
        Thread fil = new Thread(tache, "envoi-emails");
        fil.setDaemon(true);
        return fil;
    });

    public SmtpEnvoyeurEmail(String hote, int port, String utilisateur, String motDePasse, String expediteur,
                             String redirigerVers) {
        Properties proprietes = new Properties();
        proprietes.put("mail.smtp.host", hote);
        proprietes.put("mail.smtp.port", String.valueOf(port));
        proprietes.put("mail.smtp.auth", "true");
        proprietes.put("mail.smtp.starttls.enable", "true");
        proprietes.put("mail.smtp.connectiontimeout", "10000");
        proprietes.put("mail.smtp.timeout", "10000");
        this.session = Session.getInstance(proprietes, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(utilisateur, motDePasse);
            }
        });
        this.expediteur = expediteur;
        this.redirigerVers = redirigerVers == null || redirigerVers.isBlank() ? null : redirigerVers.trim();
    }

    /** Lit {@code email.properties} ; vide si le fichier n'existe pas. */
    public static Optional<EnvoyeurEmail> depuisFichier(Path fichier) {
        if (!Files.exists(fichier)) {
            return Optional.empty();
        }
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
            p.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de " + fichier + " impossible", e);
        }
        return Optional.of(new SmtpEnvoyeurEmail(p.getProperty("smtp.hote"),
                Integer.parseInt(p.getProperty("smtp.port", "587")), p.getProperty("smtp.utilisateur"),
                p.getProperty("smtp.motDePasse"), p.getProperty("smtp.expediteur", p.getProperty("smtp.utilisateur")),
                p.getProperty("smtp.redirigerVers")));
    }

    @Override
    public void envoyer(String destinataire, String sujet, String corps) {
        String vers = redirigerVers == null ? destinataire : redirigerVers;
        String objet = redirigerVers == null ? sujet : "[pour " + destinataire + "] " + sujet;
        envois.submit(() -> envoyerMaintenant(vers, objet, corps));
    }

    private void envoyerMaintenant(String destinataire, String sujet, String corps) {
        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(expediteur));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinataire));
            message.setSubject(sujet, "UTF-8");
            message.setText(corps, "UTF-8");
            Transport.send(message);
            LOG.log(System.Logger.Level.INFO, "E-mail envoyé à " + destinataire + " : " + sujet);
        } catch (MessagingException e) {
            LOG.log(System.Logger.Level.WARNING, "Envoi de l'e-mail à " + destinataire + " impossible : "
                    + e.getMessage(), e);
        }
    }
}

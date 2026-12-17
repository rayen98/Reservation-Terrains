package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/**
 * Champs de saisie qui n'acceptent que des valeurs valides (ENF07) : listes déroulantes pour les heures
 * et durées, dates tolérantes à une saisie incorrecte, montants vérifiés avec un message clair.
 */
public final class Saisie {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Saisie() {
    }

    /** Liste des profils d'un client : normal ou étudiant, ou bien abonné et bloqué tant que l'abonnement dure. */
    public static ComboBox<Profil> profil(Utilisateur compte) {
        ComboBox<Profil> profil = liste(List.of(), Profil::getLibelle, null);
        afficherProfil(profil, compte);
        return profil;
    }

    /** RG12 : un abonné garde son profil jusqu'à la fin de l'abonnement ; ensuite il redevient normal ou étudiant. */
    public static void afficherProfil(ComboBox<Profil> profil, Utilisateur compte) {
        LocalDate aujourdhui = LocalDate.now();
        boolean abonne = compte != null && compte.abonnementActif(aujourdhui);
        profil.getItems().setAll(abonne ? List.of(Profil.ABONNE) : List.of(Profil.NORMAL, Profil.ETUDIANT));
        profil.setValue(compte == null ? Profil.NORMAL : compte.profilEnVigueur(aujourdhui));
        profil.setDisable(abonne);
    }

    public static <T> ComboBox<T> liste(Collection<T> valeurs, Function<T, String> libelle, T defaut) {
        ComboBox<T> liste = new ComboBox<>(FXCollections.observableArrayList(valeurs));
        liste.setConverter(new StringConverter<>() {
            @Override
            public String toString(T valeur) {
                return valeur == null ? "" : libelle.apply(valeur);
            }

            @Override
            public T fromString(String texte) {
                return null;
            }
        });
        liste.setValue(defaut);
        return liste;
    }

    /** Heures par pas de 30 minutes (RG01), bornes incluses. */
    public static ComboBox<LocalTime> heures(LocalTime premiere, LocalTime derniere, LocalTime defaut) {
        List<LocalTime> heures = new ArrayList<>();
        for (LocalTime h = premiere; !h.isAfter(derniere); h = h.plusMinutes(30)) {
            heures.add(h);
            if (h.equals(LocalTime.of(23, 30))) {
                break;
            }
        }
        return liste(heures, Format::heure, defaut);
    }


    public static DatePicker date(LocalDate initiale) {
        DatePicker selecteur = new DatePicker(initiale);
        selecteur.setPromptText("jj/mm/aaaa");
        selecteur.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : FORMAT_DATE.format(date);
            }

            @Override
            public LocalDate fromString(String texte) {
                if (texte == null || texte.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(texte.trim(), FORMAT_DATE);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        // JavaFX met le texte à jour après les autres écouteurs : sans ceci, valeur() y relirait l'ancienne date.
        selecteur.valueProperty().addListener((o, ancienne, nouvelle) ->
                selecteur.getEditor().setText(selecteur.getConverter().toString(nouvelle)));
        return selecteur;
    }

    /** Lit la date saisie (y compris tapée au clavier) ou refuse avec un message clair. */
    public static LocalDate valeur(DatePicker selecteur, String champ) {
        String texte = selecteur.getEditor().getText();
        LocalDate date = texte == null || texte.isBlank()
                ? selecteur.getValue()
                : selecteur.getConverter().fromString(texte);
        if (date == null) {
            throw new RegleMetierException("SAISIE", "Date invalide pour « " + champ + " » (format jj/mm/aaaa)");
        }
        selecteur.setValue(date);
        return date;
    }

    public static <T> T valeur(ComboBox<T> liste, String champ) {
        if (liste.getValue() == null) {
            throw new RegleMetierException("SAISIE", "Choisissez une valeur pour « " + champ + " »");
        }
        return liste.getValue();
    }

    public static BigDecimal montant(TextField champ, String libelle) {
        String texte = champ.getText() == null ? "" : champ.getText().trim().replace(',', '.').replace(" ", "");
        try {
            return new BigDecimal(texte);
        } catch (NumberFormatException e) {
            throw new RegleMetierException("SAISIE", "Nombre invalide pour « " + libelle + " » (exemple : 40 ou 12,5)");
        }
    }
}

package com.complexe.reservation.modele.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** Mise en forme des dates, heures et montants pour l'affichage et les messages. */
public final class Format {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private Format() {
    }

    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    /** Nom du mois avec une majuscule, ex. « Décembre ». */
    public static String mois(Month mois) {
        String nom = mois.getDisplayName(TextStyle.FULL_STANDALONE, Locale.FRENCH);
        return Character.toUpperCase(nom.charAt(0)) + nom.substring(1);
    }

    /** Ex. « Décembre 2026 ». */
    public static String mois(YearMonth mois) {
        return mois(mois.getMonth()) + " " + mois.getYear();
    }

    public static String heure(LocalTime heure) {
        return heure == null ? "" : HEURE.format(heure);
    }

    public static String montant(BigDecimal montant) {
        if (montant == null) {
            return "";
        }
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.FRANCE));
        return format.format(montant.setScale(2, RoundingMode.HALF_UP)) + " DT";
    }

    public static String pourcentage(BigDecimal pourcentage) {
        String valeur = pourcentage.stripTrailingZeros().toPlainString();
        return (pourcentage.signum() > 0 ? "+" : "") + valeur + " %";
    }
}

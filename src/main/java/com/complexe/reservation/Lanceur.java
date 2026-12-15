package com.complexe.reservation;

/**
 * Point d'entrée de l'interface graphique.
 * Classe séparée de {@link AppliFX} pour pouvoir lancer JavaFX depuis le classpath (VS Code, mvn javafx:run).
 */
public final class Lanceur {

    private Lanceur() {
    }

    public static void main(String[] args) {
        javafx.application.Application.launch(AppliFX.class, args);
    }
}

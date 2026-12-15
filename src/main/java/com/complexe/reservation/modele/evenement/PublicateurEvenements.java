package com.complexe.reservation.modele.evenement;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Pattern Observer (sujet) : les services publient un événement sans connaître les destinataires.
 * Une erreur chez un observateur (ex. serveur e-mail injoignable) n'empêche ni l'action métier
 * ni les autres observateurs de réagir.
 */
public class PublicateurEvenements {

    private static final System.Logger LOG = System.getLogger(PublicateurEvenements.class.getName());

    private final List<ObservateurReservation> observateurs = new CopyOnWriteArrayList<>();

    public void abonner(ObservateurReservation observateur) {
        observateurs.add(observateur);
    }

    public void desabonner(ObservateurReservation observateur) {
        observateurs.remove(observateur);
    }

    public void publier(EvenementReservation evenement) {
        for (ObservateurReservation observateur : observateurs) {
            try {
                observateur.surEvenement(evenement);
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "L'observateur " + observateur.getClass().getSimpleName()
                        + " a échoué sur " + evenement.type() + " : " + e.getMessage(), e);
            }
        }
    }
}

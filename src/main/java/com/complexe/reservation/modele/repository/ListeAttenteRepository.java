package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.TypeTerrain;
import java.time.LocalDate;
import java.util.List;

public interface ListeAttenteRepository extends Repository<InscriptionAttente> {

    /** Inscriptions non expirées d'un type de terrain à une date, de la plus ancienne à la plus récente. */
    List<InscriptionAttente> trouverActivesParJour(TypeTerrain type, LocalDate date);

    /** Toutes les inscriptions non expirées (EN_ATTENTE ou PREVENU). */
    List<InscriptionAttente> trouverActives();

    List<InscriptionAttente> trouverParClient(int clientId);

    void supprimer(int id);
}

package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.TarifSaisonnier;
import java.time.LocalDate;
import java.util.Optional;

public interface TarifSaisonnierRepository extends Repository<TarifSaisonnier> {

    void supprimer(int id);

    /** RG14 : les périodes ne se chevauchent pas, il y a donc au plus un tarif actif par jour. */
    default Optional<TarifSaisonnier> trouverActif(LocalDate date) {
        return trouverTous().stream().filter(t -> t.estActif(date)).findFirst();
    }
}

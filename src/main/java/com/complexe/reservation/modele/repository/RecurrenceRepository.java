package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.Recurrence;
import java.util.List;

public interface RecurrenceRepository extends Repository<Recurrence> {

    default List<Recurrence> trouverParClient(int clientId) {
        return trouverTous().stream().filter(r -> r.getClientId() == clientId).toList();
    }
}

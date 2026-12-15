package com.complexe.reservation.modele.repository;

import java.util.List;
import java.util.Optional;

/**
 * ENF09 : le métier ne dépend que de ces interfaces, jamais de JDBC.
 * {@code sauvegarder} insère l'objet s'il n'a pas d'identifiant (et le lui attribue), sinon le met à jour.
 */
public interface Repository<T> {

    T sauvegarder(T entite);

    Optional<T> trouverParId(int id);

    List<T> trouverTous();
}

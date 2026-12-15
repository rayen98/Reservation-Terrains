package com.complexe.reservation.modele.repository.memoire;

import com.complexe.reservation.modele.repository.Repository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

/** Base des repositories en mémoire, utilisés par les tests et la démonstration (pas de base requise). */
abstract class DepotMemoire<T> implements Repository<T> {

    private final Map<Integer, T> donnees = new ConcurrentSkipListMap<>();
    private final AtomicInteger sequence = new AtomicInteger();

    protected abstract Integer idDe(T entite);

    protected abstract void attribuerId(T entite, int id);

    @Override
    public T sauvegarder(T entite) {
        if (idDe(entite) == null) {
            attribuerId(entite, sequence.incrementAndGet());
        }
        donnees.put(idDe(entite), entite);
        return entite;
    }

    @Override
    public Optional<T> trouverParId(int id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public List<T> trouverTous() {
        return new ArrayList<>(donnees.values());
    }

    public void supprimer(int id) {
        donnees.remove(id);
    }

    protected List<T> filtrer(Predicate<T> condition) {
        return donnees.values().stream().filter(condition).toList();
    }
}

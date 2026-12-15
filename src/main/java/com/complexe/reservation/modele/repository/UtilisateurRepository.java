package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.Utilisateur;
import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends Repository<Utilisateur> {

    Optional<Utilisateur> trouverParEmail(String email);

    default List<Utilisateur> trouverGerants() {
        return trouverTous().stream().filter(Utilisateur::estGerant).toList();
    }
}

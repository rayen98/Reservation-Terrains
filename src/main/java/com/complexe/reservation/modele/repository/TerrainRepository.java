package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import java.util.List;

public interface TerrainRepository extends Repository<Terrain> {

    default List<Terrain> trouverParType(TypeTerrain type) {
        return trouverTous().stream().filter(t -> t.getType() == type).toList();
    }
}

-- Données de départ : les terrains du complexe.
-- Le compte gérant est créé par l'application au premier démarrage (mot de passe haché).
USE padel_foot5;

INSERT INTO terrain (nom, type, capacite_max, heure_ouverture, heure_fermeture, prix_base, prix_option, actif) VALUES
    ('Terrain Padel A', 'PADEL', 4, '08:00:00', '23:00:00', 40.00, 5.00, TRUE),
    ('Terrain Padel B', 'PADEL', 4, '08:00:00', '23:00:00', 40.00, 5.00, TRUE),
    ('Foot 5 A', 'FOOT5', 10, '08:00:00', '23:00:00', 80.00, 20.00, TRUE);

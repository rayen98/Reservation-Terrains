-- Schéma de la base MySQL / MariaDB (XAMPP) - Réservation de terrains Padel / Foot 5
-- ATTENTION : ce script supprime et recrée toutes les tables (les données sont perdues).
-- Exécution : phpMyAdmin > Importer, ou
--   C:\xampp\mysql\bin\mysql.exe -u root < database\schema.sql

CREATE DATABASE IF NOT EXISTS padel_foot5 CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE padel_foot5;

DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS paiement;
DROP TABLE IF EXISTS liste_attente;
DROP TABLE IF EXISTS reservation;
DROP TABLE IF EXISTS recurrence;
DROP TABLE IF EXISTS tarif_saisonnier;
DROP TABLE IF EXISTS terrain;
DROP TABLE IF EXISTS utilisateur;

CREATE TABLE utilisateur (
    id                  INT AUTO_INCREMENT PRIMARY KEY,
    nom                 VARCHAR(100) NOT NULL,
    prenom              VARCHAR(100) NOT NULL,
    email               VARCHAR(190) NOT NULL UNIQUE,
    telephone           VARCHAR(30),
    mot_de_passe_hash   VARCHAR(255) NOT NULL,
    role                ENUM('CLIENT', 'GERANT') NOT NULL DEFAULT 'CLIENT',
    profil              ENUM('NORMAL', 'ETUDIANT', 'ABONNE') NOT NULL DEFAULT 'NORMAL',
    date_fin_abonnement DATE NULL,
    nb_absences         INT NOT NULL DEFAULT 0,
    suspendu            BOOLEAN NOT NULL DEFAULT FALSE
) ENGINE = InnoDB;

CREATE TABLE terrain (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    nom             VARCHAR(100) NOT NULL,
    type            ENUM('PADEL', 'FOOT5') NOT NULL,
    capacite_max    INT NOT NULL,
    heure_ouverture TIME NOT NULL,
    heure_fermeture TIME NOT NULL,
    prix_base       DECIMAL(10, 2) NOT NULL COMMENT 'prix d''une heure',
    prix_option     DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT 'raquettes (padel) ou arbitre (foot 5)',
    actif           BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE = InnoDB;

CREATE TABLE tarif_saisonnier (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL,
    date_debut  DATE NOT NULL,
    date_fin    DATE NOT NULL,
    pourcentage DECIMAL(5, 2) NOT NULL COMMENT 'ex. 10 = +10 %, -15 = -15 %'
) ENGINE = InnoDB;

CREATE TABLE recurrence (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    client_id    INT NOT NULL,
    terrain_id   INT NOT NULL,
    jour_semaine ENUM('LUNDI', 'MARDI', 'MERCREDI', 'JEUDI', 'VENDREDI', 'SAMEDI', 'DIMANCHE') NOT NULL,
    heure_debut  TIME NOT NULL,
    duree        INT NOT NULL,
    date_debut   DATE NOT NULL,
    date_fin     DATE NOT NULL,
    abonnement   BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_recurrence_client FOREIGN KEY (client_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_recurrence_terrain FOREIGN KEY (terrain_id) REFERENCES terrain (id)
) ENGINE = InnoDB;

CREATE TABLE reservation (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    client_id        INT NOT NULL,
    terrain_id       INT NOT NULL,
    recurrence_id    INT NULL,
    date_reservation DATE NOT NULL,
    heure_debut      TIME NOT NULL,
    duree            INT NOT NULL,
    nb_joueurs       INT NOT NULL,
    nb_raquettes     INT NOT NULL DEFAULT 0 COMMENT 'padel : une raquette par joueur au plus',
    avec_raquettes   BOOLEAN NOT NULL DEFAULT FALSE,
    avec_arbitre     BOOLEAN NOT NULL DEFAULT FALSE,
    etat             ENUM('EN_ATTENTE_PAIEMENT', 'PAYEE', 'TERMINEE', 'ANNULEE', 'NO_SHOW') NOT NULL,
    prix_total       DECIMAL(10, 2) NOT NULL,
    date_creation    DATETIME NOT NULL,
    CONSTRAINT fk_reservation_client FOREIGN KEY (client_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_reservation_terrain FOREIGN KEY (terrain_id) REFERENCES terrain (id),
    CONSTRAINT fk_reservation_recurrence FOREIGN KEY (recurrence_id) REFERENCES recurrence (id),
    INDEX idx_reservation_terrain_date (terrain_id, date_reservation)
) ENGINE = InnoDB;

CREATE TABLE paiement (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    reservation_id INT NOT NULL,
    montant        DECIMAL(10, 2) NOT NULL,
    date_paiement  DATETIME NOT NULL,
    type           ENUM('PAIEMENT', 'REMBOURSEMENT') NOT NULL,
    remis          BOOLEAN NOT NULL DEFAULT TRUE COMMENT 'remboursement remis en espèces au client',
    CONSTRAINT fk_paiement_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id)
) ENGINE = InnoDB;

CREATE TABLE liste_attente (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    client_id         INT NOT NULL,
    type_terrain      ENUM('PADEL', 'FOOT5') NOT NULL,
    date_creneau      DATE NOT NULL,
    heure_debut       TIME NOT NULL,
    duree             INT NOT NULL,
    date_inscription  DATETIME NOT NULL,
    date_notification DATETIME NULL,
    statut            ENUM('EN_ATTENTE', 'PREVENU', 'EXPIRE') NOT NULL DEFAULT 'EN_ATTENTE',
    CONSTRAINT fk_attente_client FOREIGN KEY (client_id) REFERENCES utilisateur (id),
    INDEX idx_attente_creneau (type_terrain, date_creneau)
) ENGINE = InnoDB;

-- Journal des messages de l'application (UC17). utilisateur_id NULL = message pour les gérants.
CREATE TABLE notification (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    utilisateur_id INT NULL,
    message        VARCHAR(1000) NOT NULL,
    date_envoi     DATETIME NOT NULL,
    CONSTRAINT fk_notification_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id)
) ENGINE = InnoDB;

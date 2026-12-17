# Réservation de terrains (Padel / Foot 5)

Mini-projet POO Avancée & Design Patterns : application de réservation pour un complexe sportif
(padel et foot 5), avec paiement en espèces sur place, liste d'attente, tarifs et statistiques.

## Lancer le projet

Prérequis : JDK 25, Maven 3.9+, XAMPP (MySQL/MariaDB démarré).

```bash
# 1. Créer la base (UNIQUEMENT la première fois : supprime et recrée les tables)
C:\xampp\mysql\bin\mysql.exe -u root < database/schema.sql
C:\xampp\mysql\bin\mysql.exe -u root < database/donnees.sql

# 2. Compiler et lancer les tests (le test MySQL est ignoré si XAMPP est éteint)
mvn test

# 3. Lancer l'interface graphique JavaFX (MySQL de XAMPP démarré)
mvn javafx:run

# (option) Démonstration console du cœur métier, en mémoire, sans base
mvn compile exec:java
```

Dans VS Code, on peut aussi lancer directement la classe `com.complexe.reservation.Lanceur`.

**Base déjà installée** : inutile de réimporter `schema.sql` (cela effacerait les données). Au démarrage,
`MiseAJourBase` ajoute ce qui manque (colonne `reservation.nb_raquettes`) et renomme « Padel 1 » / « Padel 2 »
en « Terrain Padel A » / « Terrain Padel B ». Chaque étape ne s'exécute qu'une fois.

**Compte gérant** créé automatiquement au premier démarrage : `gerant@gmail.com` / `gerant123`
(à changer avant toute utilisation réelle). Les clients créent leur compte depuis l'écran d'accueil.

**Comptes de démonstration**, créés aussi au premier démarrage sur chaque poste :

| Compte | E-mail | Mot de passe |
|---|---|---|
| Admin (gérant) | `admin@gmail.com` | `1234` |
| User (client) | `user@gmail.com` | `1234` |

## Interface (JavaFX)

| Écran | Cas d'utilisation |
|---|---|
| Accueil (visiteur) | UC03 : on choisit seulement la date (calendrier, ou ◀ / ▶ pour un jour avant / après) ; un bloc par terrain, heures de début en vert (libre), rouge (déjà réservé) ou gris (passé). Bouton « Découvrir nos tarifs » : tableau des prix d'un match et conditions point par point. Boutons UC01 Créer un compte, UC02 Se connecter |
| Client > Réserver | UC04 : on choisit seulement la date (calendrier, ou ◀ / ▶ pour un jour avant / après, d'aujourd'hui à la limite de 14 jours) ; un bloc par terrain avec toutes ses heures de début, en vert (libre), rouge (réservé) ou gris (passé) ; un clic sur une heure choisit le terrain et l'heure, sans choix du type ni de la durée ; UC05 récapitulatif du prix ; UC06 nombre de raquettes (padel) ou arbitre (foot 5) ; UC07 liste d'attente si tous les terrains du type sont pris ; UC18 chaque semaine ; UC11 bouton « M'abonner » (l'heure choisie, 4 semaines de suite, -20 %, dates et total montrés avant confirmation) |
| Client > Mes réservations | UC10, RG15 modifier (fenêtre avec le nouveau prix), UC09 annuler (conditions affichées), suivi des listes d'attente |
| Client > Mon compte | Modifier nom, prénom, e-mail, téléphone, profil (normal/étudiant) et mot de passe ; état de l'abonnement (actif jusqu'au …, ou réservé et à payer) ; absences |
| Client / Gérant > Notifications | UC17 journal des notifications |
| Gérant > Planning | Boutons « À venir » (aujourd'hui et après) et « Historique » (jours passés, le plus récent en premier) ; les réservations dans un seul tableau, triées par date avec une séparation entre les jours ; on fait défiler ou on va à une date (tapée ou choisie dans le calendrier, bouton « Aujourd'hui ») ; UC08 encaisser (pour un match d'abonnement, tout le mois d'un coup), UC13 absence (réservation non payée), UC09 annuler au comptoir ; plus de bouton « arrivée » (voir UC12 automatisé) |
| Gérant > Remboursements | UC09 étape 5 : remboursement remis |
| Gérant > Terrains et tarifs | UC14 terrains, UC15 prix de l'heure et des options |
| Gérant > Tarifs saisonniers | UC19 |
| Gérant > Clients | Liste de tous les comptes avec filtres « Tous les clients », « Comptes actifs », « Comptes suspendus », « Gérants » (nombre de comptes sur chaque bouton) ; modifier un client (nom, prénom, e-mail, téléphone, profil, nouveau mot de passe s'il l'a oublié) ; suspendre ; UC20 réactiver ; « Créer un compte client » (au comptoir ou au téléphone, mêmes règles que l'inscription) ; « Créer un compte gérant » pour un nouvel employé (un compte client ne change jamais de rôle) |
| Gérant > Statistiques | UC16 : trois boutons, « Ce mois-ci » (toujours le mois en cours, rien à choisir), « Année » (année au choix, avec le détail mois par mois) et « Depuis l'ouverture » (de la première réservation à aujourd'hui, avec le détail année par année) ; réservations, taux d'occupation, annulations, absences, chiffre d'affaires ; recalculées dès qu'on change de bouton ou d'année, et toutes seules quand un événement arrive pendant qu'elles sont à l'écran (Observer) |

Toutes les actions passent par `Dialogues.executer` : une règle non respectée affiche son message
(ENF06) et une saisie invalide est redemandée sans fermer l'application (ENF07). Les heures et nombres se
choisissent dans des listes, ce qui empêche les valeurs impossibles. Au démarrage puis chaque minute, l'interface appelle
`terminerMatchsCommences()` (une réservation payée passe à « terminée » au début du match, UC12 automatisé)
et `traiterExpirations()` pour faire avancer les listes d'attente (RG10).

Configuration :
- **Base** : `src/main/resources/db.properties` (root sans mot de passe par défaut). Pour d'autres valeurs,
  créer `db.local.properties` à la racine (non versionné).
- **E-mails** : copier `email.properties.exemple` en `email.properties` (non versionné) et y mettre l'adresse Gmail
  du complexe et son mot de passe d'application. Sans ce fichier, les e-mails sont seulement écrits dans les logs.
  Les e-mails partent en arrière-plan (l'écran ne se fige pas). Tant que la base contient des comptes de test,
  garder `smtp.redirigerVers` : tous les e-mails arrivent alors à votre adresse, avec le vrai destinataire dans l'objet.

## Architecture (MVC)

```
com.complexe.reservation
├── Lanceur, AppliFX       démarrage : crée le modèle, la fenêtre principale et son contrôleur
├── Main                   démonstration console (mvn compile exec:java)
├── modele/                MODÈLE : données et règles métier, sans aucun code d'interface
│   ├── Reservation, Terrain, Utilisateur…   entités
│   ├── etat/              pattern State : un état par classe
│   ├── tarif/             pattern Strategy (PolitiqueTarifaire) + CalculateurPrix
│   │   └── option/        pattern Decorator (Prestation, OptionRaquettes, OptionArbitre)
│   ├── evenement/         pattern Observer : PublicateurEvenements, ObservateurReservation
│   ├── observateur/       abonnés : journal, e-mail, liste d'attente
│   ├── service/           cas d'utilisation (CompteService, ReservationService…)
│   ├── repository/        interfaces DAO (le métier ne dépend que d'elles)
│   │   ├── jdbc/          implémentation MySQL
│   │   └── memoire/       implémentation en mémoire (tests, démo)
│   ├── email/             envoi SMTP (Jakarta Mail)
│   ├── exception/, util/  erreur métier, mise en forme des dates et montants
│   └── Application        assemblage du modèle : choix MySQL / mémoire, abonnement des observateurs
├── vue/                   VUE : écrans JavaFX ; ils affichent ce qu'on leur donne, sans appeler le modèle
│   ├── FenetrePrincipale, FenetresCompte, VueVisiteur, VueClient, VueGerant
│   └── Onglet…            un onglet par groupe de cas d'utilisation
└── controleur/            CONTRÔLEUR : un par écran ; reçoit les clics, appelle le modèle, met à jour la vue
    ├── ControleurPrincipal    navigation : visiteur, connexion, espace client ou gérant
    ├── EcranObservateur       Observer : l'onglet affiché se recharge à chaque événement
    └── Controleur…            ControleurReserver, ControleurPlanning, ControleurTerrains…
```

Chaque écran suit le même schéma : la vue (`vue/OngletPlanning`) crée les champs et les boutons ;
son contrôleur (`controleur/ControleurPlanning`) relie les boutons à ses actions, appelle le modèle
(`app.reservations().encaisser(...)`) puis donne les nouvelles données à la vue (`vue.afficher(...)`).

L'heure courante est injectée partout via `java.time.Clock` (ENF08) : les tests font avancer le temps
(`HorlogeReglable`) pour vérifier les délais de 15 min, 30 min et 14 jours.

## Diagramme de classes

```mermaid
classDiagram
    class Utilisateur {
        id, nom, prenom, email, role, profil
        dateFinAbonnement, nbAbsences, suspendu
        politiqueTarifaire(date) PolitiqueTarifaire
        souscrireAbonnement(dateFin)
        enregistrerAbsence() boolean
        reactiver()
    }
    class Terrain {
        id, nom, type, heureOuverture, heureFermeture
        prixBase, prixOption, actif
        estOuvert(debut, duree) boolean
        calculerPrixBase(duree) BigDecimal
    }
    class Reservation {
        id, clientId, terrainId, date, heureDebut, duree
        nbJoueurs, nbRaquettes, avecArbitre, prixTotal
        payer() annuler() terminer() declarerAbsence() verifierModification()
    }
    class Builder {
        client() terrain() creneau() joueurs()
        raquettes() avecArbitre() prix() modification()
        build() Reservation
    }
    class EtatReservation {
        <<interface>>
        payer() annuler() terminer() declarerAbsence() verifierModification()
    }
    class PolitiqueTarifaire {
        <<interface>>
        appliquer(prix, heurePleine) BigDecimal
    }
    class Prestation {
        <<interface>>
        prix() BigDecimal
        description() String
    }
    class OptionDecorator {
        <<abstract>>
    }
    class ObservateurReservation {
        <<interface>>
        surEvenement(evenement)
    }
    class Recurrence {
        jourSemaine, heureDebut, duree, dateDebut, dateFin, abonnement
        dates() List~LocalDate~
        finAbonnement() LocalDate
    }
    class Paiement {
        montant, datePaiement, type, remis
    }
    class InscriptionAttente {
        typeTerrain, dateCreneau, heureDebut, duree, statut
    }
    class TarifSaisonnier {
        dateDebut, dateFin, pourcentage
        estActif(date) appliquer(prix)
    }

    Reservation *-- Builder
    Reservation --> EtatReservation : état courant
    EtatReservation <|.. EtatEnAttentePaiement
    EtatReservation <|.. EtatPayee
    EtatReservation <|.. EtatTerminee
    EtatReservation <|.. EtatAnnulee
    EtatReservation <|.. EtatNoShow
    PolitiqueTarifaire <|.. TarifNormal
    PolitiqueTarifaire <|.. TarifEtudiant
    PolitiqueTarifaire <|.. TarifAbonne
    Utilisateur ..> PolitiqueTarifaire : porte
    Prestation <|.. PrestationTerrain
    Prestation <|.. OptionDecorator
    OptionDecorator <|-- OptionRaquettes
    OptionDecorator <|-- OptionArbitre
    OptionDecorator o-- Prestation : enveloppe
    PublicateurEvenements o-- ObservateurReservation
    ObservateurReservation <|.. JournalObservateur
    ObservateurReservation <|.. EmailObservateur
    ObservateurReservation <|.. ListeAttenteObservateur
    ObservateurReservation <|.. EcranObservateur
    Utilisateur "1" -- "0..*" Reservation
    Terrain "1" -- "0..*" Reservation
    Recurrence "0..1" -- "0..*" Reservation
    Reservation "1" -- "0..*" Paiement
    Utilisateur "1" -- "0..*" InscriptionAttente
    Reservation ..> TarifSaisonnier : utilise
```

## Patterns

| Pattern | Où | Problème réglé |
|---|---|---|
| Builder | `Reservation.Builder` | Les 3 champs obligatoires et 3 optionnels ne passent pas par des constructeurs télescopiques ; `build()` vérifie RG01, RG02, RG04, RG05, RG06 : aucune réservation invalide n'existe. Une modification (RG15) repasse par le Builder (`modification(ancienne)`), donc par les mêmes règles. |
| Strategy | `modele.tarif.PolitiqueTarifaire`, `TarifNormal/Etudiant/Abonne` | La remise par profil n'est pas codée en if/else ; une nouvelle offre = une nouvelle classe. |
| Decorator | `modele.tarif.option.*` | Les options se cumulent librement sans une sous-classe par combinaison. |
| State | `modele.etat.*` | Les règles des 5 états × 5 actions (payer, annuler, terminer, absence, modifier) sont regroupées par état ; une action interdite est refusée avec l'état actuel. |
| Observer | `modele.evenement.*`, `modele.observateur.*` | Le service publie un événement ; journal, e-mail et liste d'attente réagissent sans que le service les connaisse (UC07, UC09, UC13, UC17). Côté interface, `controleur.EcranObservateur` recharge l'onglet affiché (planning, remboursements, statistiques UC16, mes réservations, notifications) : par exemple la ligne d'un match payé passe seule à « terminée », le chiffre d'affaires change dès un encaissement. Les onglets de saisie (Réserver, Mon compte, Terrains…) ne s'abonnent pas, pour ne pas effacer une saisie ; à la déconnexion, les onglets se désabonnent. |

## Choix d'interprétation des règles

- **Durée d'un match (RG01)** : 90 minutes, toujours (`Reservation.DUREE_MATCH`). Le prix d'un match vaut donc
  1,5 × le prix de l'heure du terrain (padel 40 DT/h → 60 DT ; foot 5 80 DT/h → 120 DT, en heures creuses).
- **Joueurs (RG04)** : padel de 2 à 4 joueurs ; foot 5 exactement 10 joueurs (`TypeTerrain.joueursMin` / `capaciteMax`).
- **Ordre du calcul du prix** (RG11, RG14) : prix horaire × durée, puis +25 % en heures pleines, puis tarif
  saisonnier, puis remise du profil, puis options. Les remises ne s'appliquent pas aux options.
- **Heures pleines** : un créneau est en heures pleines s'il commence à 18 h ou après en semaine, ou le week-end.
- **Prix des options (RG05)** : un prix par terrain (`prix_option`). Au padel, c'est le prix d'UNE raquette : le client
  choisit le nombre de raquettes (0 à une par joueur), 4 raquettes à 5 DT = 20 DT (`OptionRaquettes`). Au foot 5,
  c'est le prix de l'arbitre pour le match.
- **Abonnement (UC11)** : un match garanti par semaine pendant un mois. Le client choisit une heure libre dans
  « Réserver » puis « M'abonner » : 4 matchs sont réservés d'un coup (même terrain, même jour, même heure, 4 semaines
  de suite ; les semaines 2 à 4 dépassent la limite des 14 jours). Tout ou rien : si une seule semaine est prise,
  l'abonnement est refusé. Les 4 matchs sont au tarif abonné (-20 %) et se paient d'avance, en une fois, au comptoir :
  le gérant clique sur « Encaisser » sur n'importe lequel d'entre eux et tout le mois est encaissé (compté dans le
  chiffre d'affaires). L'abonnement devient actif à ce moment-là, jusqu'à 4 semaines après le premier match :
  toutes les autres réservations du client ont aussi -20 %. Le client ne peut ni annuler ni modifier un match
  d'abonnement (le gérant peut l'annuler). Un abonnement à la fois : pour renouveler, le client choisit 4 nouveaux
  matchs à partir du lendemain de la fin. Stockage : `recurrence.abonnement = TRUE`.
- **Abonnement terminé** : le client repasse au tarif normal et peut de nouveau choisir le profil étudiant.
- **Liste d'attente** : une inscription porte sur un type de terrain et un créneau exact (date, heure ; 90 min).
  `ListeAttenteService.traiterExpirations()` doit être appelé régulièrement (par exemple chaque minute par l'interface).
- **Remboursement** : enregistré « à remettre » (`paiement.remis = false`), puis marqué remis par le gérant
  (colonne `remis` ajoutée au diagramme du cahier des charges).
- **Notifications** : table `notification` ajoutée ; `utilisateur_id` nul = notification pour les gérants.
- **Récurrence** : le jour de la semaine est celui de la première date ; la 1re occurrence respecte la limite des 14 jours.
- **Fin du match (UC12 automatisé)** : le gérant n'enregistre plus l'arrivée. Une réservation payée passe à
  « terminée » dès l'heure de début du match. L'absence (RG09) ne concerne donc plus que les réservations non payées.
- **Modification (RG15)** : le client modifie date, heure, terrain (du même type), joueurs et options d'une
  réservation non payée, avant le début du match. Toutes les règles d'une nouvelle réservation sont revérifiées
  (RG03 sans compter la réservation elle-même), le prix est recalculé et la réservation garde son numéro.
  Une réservation payée ne se modifie plus : le client peut l'annuler (remboursement à 100 %).

## Entorses SOLID documentées (ENF04)

- `Utilisateur.politiqueTarifaire()` choisit la stratégie avec un `switch` sur le profil : ajouter un profil
  demande de modifier ce `switch` (une ligne). C'est le seul point de choix, le calcul lui-même reste fermé à la modification.
- `EtatReservation.depuis(statut)` fait de même pour recréer l'état lu en base.

## Tests (ENF02)

`mvn test` : au moins un test par règle de gestion (RG01 à RG15) et un par pattern.

| Classe de test | Couvre |
|---|---|
| `ReservationBuilderTest` | Builder, RG01, RG02, RG04, RG05, RG06 |
| `EtatReservationTest` | State, RG07, RG08, RG09, RG15 |
| `CalculPrixTest` | Strategy, Decorator, RG11, RG12, RG14 |
| `ReservationServiceTest` | RG03, RG07, RG08, RG09, RG13, RG15, UC11 abonnement, UC12 automatisé |
| `ListeAttenteServiceTest` | RG10, UC07 |
| `ObserverTest` | Observer, UC17 |
| `StatistiquesServiceTest` | UC16 : le mois en cours, un mois, une année mois par mois, depuis l'ouverture année par année |
| `CompteServiceTest` | UC01, UC02, UC20, création d'un client par le gérant, Mon compte (informations, mot de passe, profil après la fin d'un abonnement) |
| `MysqlIntegrationTest` | repositories JDBC sur la vraie base (ignoré si MySQL est éteint) |
| `InterfaceTest` | construit tous les écrans JavaFX, réserve en appuyant sur les boutons, refuse de modifier une réservation payée ; Observer : les statistiques à l'écran se mettent à jour seules après un paiement, plus après la déconnexion |

## Reste à faire

- Rapport final (diagrammes, fiches patterns, bilan).

package com.complexe.reservation.modele;

import com.complexe.reservation.modele.email.EnvoyeurEmail;
import com.complexe.reservation.modele.email.EnvoyeurEmailJournal;
import com.complexe.reservation.modele.email.SmtpEnvoyeurEmail;
import com.complexe.reservation.modele.evenement.PublicateurEvenements;
import com.complexe.reservation.modele.observateur.EmailObservateur;
import com.complexe.reservation.modele.observateur.JournalObservateur;
import com.complexe.reservation.modele.observateur.ListeAttenteObservateur;
import com.complexe.reservation.modele.observateur.StatistiquesObservateur;
import com.complexe.reservation.modele.repository.ListeAttenteRepository;
import com.complexe.reservation.modele.repository.NotificationRepository;
import com.complexe.reservation.modele.repository.PaiementRepository;
import com.complexe.reservation.modele.repository.RecurrenceRepository;
import com.complexe.reservation.modele.repository.ReservationRepository;
import com.complexe.reservation.modele.repository.TarifSaisonnierRepository;
import com.complexe.reservation.modele.repository.TerrainRepository;
import com.complexe.reservation.modele.repository.UtilisateurRepository;
import com.complexe.reservation.modele.repository.jdbc.ConnexionBD;
import com.complexe.reservation.modele.repository.jdbc.ListeAttenteJdbcRepository;
import com.complexe.reservation.modele.repository.jdbc.MiseAJourBase;
import com.complexe.reservation.modele.repository.jdbc.NotificationJdbcRepository;
import com.complexe.reservation.modele.repository.jdbc.PaiementJdbcRepository;
import com.complexe.reservation.modele.repository.jdbc.RecurrenceJdbcRepository;
import com.complexe.reservation.modele.repository.jdbc.ReservationJdbcRepository;
import com.complexe.reservation.modele.repository.jdbc.TarifSaisonnierJdbcRepository;
import com.complexe.reservation.modele.repository.jdbc.TerrainJdbcRepository;
import com.complexe.reservation.modele.repository.jdbc.UtilisateurJdbcRepository;
import com.complexe.reservation.modele.repository.memoire.DepotsMemoire;
import com.complexe.reservation.modele.service.CompteService;
import com.complexe.reservation.modele.service.ListeAttenteService;
import com.complexe.reservation.modele.service.MessagerieService;
import com.complexe.reservation.modele.service.ReservationService;
import com.complexe.reservation.modele.service.StatistiquesService;
import com.complexe.reservation.modele.service.TarifService;
import com.complexe.reservation.modele.service.TerrainService;
import com.complexe.reservation.modele.tarif.CalculateurPrix;
import java.nio.file.Path;
import java.time.Clock;

/**
 * Point d'assemblage : crée les repositories, les services, et abonne les observateurs.
 * C'est le seul endroit qui choisit entre MySQL et la mémoire (le métier n'en sait rien).
 */
public final class Application {

    public record Depots(UtilisateurRepository utilisateurs, TerrainRepository terrains,
                         ReservationRepository reservations, PaiementRepository paiements,
                         ListeAttenteRepository listeAttente, TarifSaisonnierRepository tarifsSaisonniers,
                         RecurrenceRepository recurrences, NotificationRepository notifications) {

        public static Depots enMemoire() {
            return new Depots(new DepotsMemoire.Utilisateurs(), new DepotsMemoire.Terrains(),
                    new DepotsMemoire.Reservations(), new DepotsMemoire.Paiements(), new DepotsMemoire.ListeAttente(),
                    new DepotsMemoire.TarifsSaisonniers(), new DepotsMemoire.Recurrences(),
                    new DepotsMemoire.Notifications());
        }

        public static Depots mysql(ConnexionBD bd) {
            return new Depots(new UtilisateurJdbcRepository(bd), new TerrainJdbcRepository(bd),
                    new ReservationJdbcRepository(bd), new PaiementJdbcRepository(bd),
                    new ListeAttenteJdbcRepository(bd), new TarifSaisonnierJdbcRepository(bd),
                    new RecurrenceJdbcRepository(bd), new NotificationJdbcRepository(bd));
        }
    }

    private final Depots depots;
    private final PublicateurEvenements publicateur = new PublicateurEvenements();
    private final StatistiquesObservateur statistiquesEnDirect = new StatistiquesObservateur();
    private final CompteService comptes;
    private final TerrainService terrains;
    private final TarifService tarifs;
    private final ReservationService reservations;
    private final ListeAttenteService listeAttente;
    private final StatistiquesService statistiques;
    private final MessagerieService messagerie;

    public Application(Depots depots, EnvoyeurEmail envoyeurEmail, Clock horloge) {
        this.depots = depots;
        CalculateurPrix calculateurPrix = new CalculateurPrix(depots.tarifsSaisonniers());
        this.comptes = new CompteService(depots.utilisateurs(), horloge);
        this.terrains = new TerrainService(depots.terrains());
        this.tarifs = new TarifService(depots.terrains(), depots.tarifsSaisonniers());
        this.reservations = new ReservationService(depots.reservations(), depots.terrains(), depots.utilisateurs(),
                depots.paiements(), depots.recurrences(), calculateurPrix, publicateur, horloge);
        this.listeAttente = new ListeAttenteService(depots.listeAttente(), reservations, depots.utilisateurs(),
                publicateur, horloge);
        this.statistiques = new StatistiquesService(depots.reservations(), depots.paiements(), depots.terrains(),
                horloge);
        this.messagerie = new MessagerieService(depots.notifications());

        // Observer : chaque destinataire s'abonne ; un nouveau canal = une classe + une ligne ici.
        publicateur.abonner(new JournalObservateur(depots.notifications()));
        publicateur.abonner(new EmailObservateur(envoyeurEmail));
        publicateur.abonner(new ListeAttenteObservateur(listeAttente));
        publicateur.abonner(statistiquesEnDirect);
    }

    /** Application branchée sur MySQL (XAMPP), avec e-mails réels si {@code email.properties} existe. */
    public static Application mysql() {
        EnvoyeurEmail email = SmtpEnvoyeurEmail.depuisFichier(Path.of("email.properties"))
                .orElseGet(EnvoyeurEmailJournal::new);
        ConnexionBD bd = ConnexionBD.depuisConfiguration();
        new MiseAJourBase(bd).appliquer();
        return new Application(Depots.mysql(bd), email, Clock.systemDefaultZone());
    }

    public static Application enMemoire(EnvoyeurEmail email, Clock horloge) {
        return new Application(Depots.enMemoire(), email, horloge);
    }

    public Depots depots() {
        return depots;
    }

    public PublicateurEvenements publicateur() {
        return publicateur;
    }

    public StatistiquesObservateur statistiquesEnDirect() {
        return statistiquesEnDirect;
    }

    public CompteService comptes() {
        return comptes;
    }

    public TerrainService terrains() {
        return terrains;
    }

    public TarifService tarifs() {
        return tarifs;
    }

    public ReservationService reservations() {
        return reservations;
    }

    public ListeAttenteService listeAttente() {
        return listeAttente;
    }

    public StatistiquesService statistiques() {
        return statistiques;
    }

    public MessagerieService messagerie() {
        return messagerie;
    }
}

package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.commande.ConclureAuthentificationCommande;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.vue.IssueConnexionVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.EnrolementRequis;
import ca.vinaitsolution.vinamedic.identite.domaine.politique.PolitiqueSecondFacteur;
import ca.vinaitsolution.vinamedic.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PeriodeSession;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.time.Instant;
import java.util.Optional;

/**
 * Fin commune des deux modes de connexion (EF-30, EF-33, ADR 0045) : depuis une plage interne de l'organisme, la session est émise ;
 * ailleurs — ou sans plage déclarée — un défi est remis et la session n'est émise qu'après le second facteur. Hors réseau sans second
 * facteur actif, l'accès est refusé (403) : on ne s'enrôle pas depuis Internet par le seul mot de passe. Chaque issue est journalisée.
 */
public class ConclureAuthentificationGestionnaire {

    static final String NON_ENROLE = "non enrôlé";

    private final Donnees donnees;
    private final Services services;

    /** Plages internes, seconds facteurs et défis du tenant. */
    public record Donnees(PlageReseauRepository plages, SecondFacteurRepository facteurs, DefiSecondFacteurRepository defis) {
    }

    /** Génération et empreinte du défi, émission de la session, durées du tenant, journal et horloge. */
    public record Services(GenerateurJetonReinitialisation generateur, EmetteurSessionLocale emetteur,
                           ParametresSessionRepository sessions, JournalAcces journal, Horloge horloge) {
    }

    public ConclureAuthentificationGestionnaire(Donnees donnees, Services services) {
        this.donnees = donnees;
        this.services = services;
    }

    public IssueConnexionVue traiter(ConclureAuthentificationCommande commande) {
        LocataireId locataire = commande.locataire();
        DefiSecondFacteur.Porteur porteur = commande.porteur();
        if (!PolitiqueSecondFacteur.estExige(commande.origine(), donnees.plages().plages(locataire))) {
            consigner(commande, EvenementAcces.Nature.CONNEXION_REUSSIE, "");
            return IssueConnexionVue.ouverte(emettre(locataire, commande.sujet(),
                    new AuthentificationSession(porteur.methode(), porteur.generation(), false), services.horloge().maintenant()));
        }
        boolean estEnrole = donnees.facteurs().charger(locataire, porteur.utilisateur()).map(SecondFacteur::etat)
                .filter(SecondFacteur.Etat::estActif).isPresent();
        consigner(commande, EvenementAcces.Nature.SECOND_FACTEUR_EXIGE, estEnrole ? "" : NON_ENROLE);
        if (!estEnrole) {
            throw new EnrolementRequis();
        }
        Instant maintenant = services.horloge().maintenant();
        JetonReinitialisation defi = services.generateur().nouveau();
        DefiSecondFacteur emis = DefiSecondFacteur.emettre(locataire, services.generateur().empreinte(defi), porteur, maintenant);
        donnees.defis().enregistrer(emis);
        return IssueConnexionVue.secondFacteur(new IssueConnexionVue.Defi(defi.reveler(), emis.expireLe()));
    }

    /** Session de la plateforme, échéance selon les durées du tenant (inactivité, durée absolue). */
    public SessionLocaleVue emettre(LocataireId locataire, SujetUtilisateur sujet, AuthentificationSession authentification,
                                    Instant authentifieLe) {
        PeriodeSession periode = services.sessions().charger(locataire)
                .orElseGet(() -> ParametresSession.parDefaut(locataire)).periode(authentifieLe);
        return services.emetteur().emettre(locataire, sujet, authentification, periode);
    }

    private void consigner(ConclureAuthentificationCommande commande, EvenementAcces.Nature nature, String detail) {
        services.journal().consigner(new EvenementAcces(commande.locataire(), nature, Optional.of(commande.sujet()),
                Optional.of(commande.porteur().methode()), commande.origine(), detail));
    }
}

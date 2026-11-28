package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.EvaluerUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.application.port.SuiviUsagers;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.AlerteEmise;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.service.ArbitrageAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dépistage d'un usager (EF-10, S1, ADR 0048) : chaque règle dont une version est en vigueur aujourd'hui est évaluée par sa
 * stratégie sur le contexte de l'usager ; un constat crée, actualise ou réarme l'alerte de la clé usager × règle (jamais de
 * doublon) avec la priorité de l'échelle du tenant ; la création et le réarmement publient {@code AlerteEmise}. Doit s'exécuter
 * dans une transaction (verrou de la clé).
 */
public class EvaluerUsagerGestionnaire {

    public static final String MODULE = "decision";

    /** Ce que le dépistage lit : contexte clinique, échelle de priorité, usagers suivis, stratégies livrées. */
    public record Depistage(ContexteClinique contexte, EchellePriorites echelle, SuiviUsagers suivi, PolitiquesDepistage politiques) {
    }

    /** Services transverses : modules inactifs du tenant, publication, identifiants, horloge. */
    public record Services(ModulesInactifs modules, PublicateurEvenements publicateur, GenerateurIdentifiant generateur,
                           Horloge horloge) {
    }

    private record EnVigueur(RegleDepistage regle, VersionRegle version) {
    }

    private final RegleRepository regles;
    private final AlerteRepository alertes;
    private final Depistage depistage;
    private final Services services;

    public EvaluerUsagerGestionnaire(RegleRepository regles, AlerteRepository alertes, Depistage depistage, Services services) {
        this.regles = regles;
        this.alertes = alertes;
        this.depistage = depistage;
        this.services = services;
    }

    public void traiter(EvaluerUsagerCommande commande) {
        LocataireId locataire = commande.locataire();
        if (services.modules().modulesInactifs(locataire).contains(MODULE)) {
            return;
        }
        commande.jourDonnee().ifPresent(jour -> depistage.suivi().suivre(locataire, commande.patient(), jour));
        LocalDate jour = services.horloge().aujourdhui();
        List<EnVigueur> enVigueur = regles.toutes(locataire).stream()
                .flatMap(regle -> regle.versionEnVigueurLe(jour).map(version -> new EnVigueur(regle, version)).stream()).toList();
        if (enVigueur.isEmpty()) {
            return;
        }
        ContexteUsager contexte = depistage.contexte().contexte(locataire, commande.patient(), jour);
        Map<String, PrioriteVue> echelle = depistage.echelle().priorites(locataire).stream()
                .collect(Collectors.toMap(PrioriteVue::code, Function.identity(), (premiere, seconde) -> premiere));
        Instant maintenant = services.horloge().maintenant();
        enVigueur.forEach(regle -> depistage.politiques().politique(regle.version().contenu().strategie())
                .evaluer(contexte, regle.version().contenu().parametres())
                .ifPresent(motif -> appliquer(new ArbitrageAlertes.Constat(new Alerte.Identite(
                        new AlerteId(services.generateur().nouveau()), new CleAlerte(locataire, commande.patient(), regle.regle().id())),
                        emission(regle.version(), motif, echelle), regle.version().contenu().delaiRearmementJours(), jour, maintenant))));
    }

    private static Emission emission(VersionRegle version, Motif motif, Map<String, PrioriteVue> echelle) {
        String code = version.contenu().priorite();
        int rang = Optional.ofNullable(echelle.get(code)).map(PrioriteVue::rang).orElse(PrioriteAlerte.HORS_ECHELLE);
        return new Emission(version.numero(), version.contenu().strategie(), new PrioriteAlerte(code, rang), motif,
                version.contenu().suggestion());
    }

    private void appliquer(ArbitrageAlertes.Constat constat) {
        CleAlerte cle = constat.identiteSiEmise().cle();
        Instant maintenant = constat.maintenant();
        switch (ArbitrageAlertes.arbitrer(alertes.verrouiller(cle.locataire(), cle.patient(), cle.regle()), constat)) {
            case ArbitrageAlertes.Emise emise -> {
                alertes.ajouter(emise.alerte());
                publier(emise.alerte(), AlerteEmise.CREEE, maintenant);
            }
            case ArbitrageAlertes.Actualisee actualisee -> {
                alertes.enregistrer(actualisee.alerte());
                if (actualisee.rearmee()) {
                    publier(actualisee.alerte(), AlerteEmise.REARMEE, maintenant);
                }
            }
            case ArbitrageAlertes.Ignoree _ -> {
                // Clôture plus récente que le délai de réarmement : le constat n'alerte pas (EF-11, alertes impertinentes limitées).
            }
        }
    }

    private void publier(Alerte alerte, String raison, Instant maintenant) {
        services.publicateur().publier(alerte.evenement(raison, maintenant));
    }
}

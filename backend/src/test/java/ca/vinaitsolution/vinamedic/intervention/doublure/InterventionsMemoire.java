package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.AuteurVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.EntreeInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.AlerteDejaTraitee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.AlerteRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Doublure en mémoire du dépôt et des lectures ; mêmes garanties que les adaptateurs (contrat) : écriture conditionnelle à la version
 * chargée, une intervention par alerte, isolation par tenant, liste de la plus récente à la plus ancienne.
 */
public final class InterventionsMemoire implements InterventionRepository {

    private final Map<InterventionId, Intervention> interventions = new LinkedHashMap<>();

    @Override
    public void ajouter(Intervention intervention) {
        Optional<AlerteRef> alerte = intervention.identite().alerte();
        boolean dejaTraitee = alerte.isPresent() && interventions.values().stream().anyMatch(existante ->
                existante.locataire().equals(intervention.locataire()) && existante.identite().alerte().equals(alerte));
        if (dejaTraitee) {
            throw new AlerteDejaTraitee();
        }
        interventions.put(intervention.id(), copie(intervention));
    }

    @Override
    public void enregistrer(Intervention intervention) {
        Intervention courante = Optional.ofNullable(interventions.get(intervention.id()))
                .filter(trouvee -> trouvee.locataire().equals(intervention.locataire())).orElseThrow(InterventionIntrouvable::new);
        if (!courante.revision().version().equals(intervention.versionChargee())) {
            throw courante.revision().concurrente();
        }
        interventions.put(intervention.id(), copie(intervention));
    }

    @Override
    public Optional<Intervention> parId(LocataireId locataire, InterventionId id) {
        return Optional.ofNullable(interventions.get(id)).filter(trouvee -> trouvee.locataire().equals(locataire)).map(this::copie);
    }

    private Page<InterventionResumeVue> lister(LocataireId locataire, CriteresInterventions criteres, Pagination pagination) {
        Predicate<Intervention> filtre = intervention -> intervention.locataire().equals(locataire)
                && criteres.patient().map(patient -> patient.equals(intervention.identite().patient().valeur())).orElse(true)
                && criteres.type().map(type -> type.equals(intervention.type().code())).orElse(true)
                && criteres.resultat().map(code -> intervention.resultat().map(CodeValeur::code).equals(Optional.of(code))).orElse(true)
                && (!criteres.estEnAttente() || intervention.resultat().isEmpty());
        List<InterventionResumeVue> toutes = interventions.values().stream().filter(filtre)
                .sorted(Comparator.comparing((Intervention intervention) -> intervention.consignation().ecriture().le()).reversed()
                        .thenComparing(intervention -> intervention.id().valeur()))
                .map(InterventionsMemoire::resume).toList();
        List<InterventionResumeVue> page = toutes.stream().skip(pagination.decalage()).limit(pagination.taille()).toList();
        return new Page<>(page, pagination.page(), pagination.taille(), toutes.size());
    }

    private Optional<InterventionVue> lire(LocataireId locataire, InterventionId id) {
        return parId(locataire, id).map(intervention -> new InterventionVue(resume(intervention), intervention.historique().stream()
                .map(InterventionsMemoire::entree).toList()));
    }

    /** Les lectures (CQRS) sur les mêmes données. */
    public InterventionLecture lecture() {
        return new InterventionLecture() {
            @Override
            public Page<InterventionResumeVue> lister(LocataireId locataire, CriteresInterventions criteres, Pagination pagination) {
                return InterventionsMemoire.this.lister(locataire, criteres, pagination);
            }

            @Override
            public Optional<InterventionVue> parId(LocataireId locataire, InterventionId id) {
                return lire(locataire, id);
            }
        };
    }

    private Intervention copie(Intervention intervention) {
        return new Intervention(intervention.identite(), intervention.historique(), intervention.revision());
    }

    private static InterventionResumeVue resume(Intervention intervention) {
        EntreeHistorique consignation = intervention.consignation();
        return new InterventionResumeVue(intervention.id().valeur(), intervention.identite().patient().valeur(),
                intervention.identite().alerte().map(AlerteRef::valeur), intervention.du(), new InterventionResumeVue.Etat(
                ValeurInterventionVue.inconnue(intervention.type().code()),
                intervention.resultat().map(code -> ValeurInterventionVue.inconnue(code.code())), intervention.recommandation().valeur()),
                new InterventionResumeVue.Consignation(consignation.ecriture().le(), AuteurVue.lu(consignation.ecriture().par().sujet())),
                intervention.dernierSuiviDu(), intervention.historique().size(), intervention.revision().version().numero());
    }

    private static EntreeInterventionVue entree(EntreeHistorique entree) {
        return new EntreeInterventionVue(entree.rang(), entree.nature().name(), entree.datee(), entree.ecriture().le(),
                AuteurVue.lu(entree.ecriture().par().sujet()), entree.valeurs().type().map(code -> ValeurInterventionVue.inconnue(code.code())),
                entree.valeurs().resultat().map(code -> ValeurInterventionVue.inconnue(code.code())),
                entree.valeurs().texte().map(Texte::valeur), entree.motif().map(Texte::valeur));
    }
}

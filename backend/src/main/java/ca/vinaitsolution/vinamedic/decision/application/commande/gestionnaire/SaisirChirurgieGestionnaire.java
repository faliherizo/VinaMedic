package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.decision.application.commande.SaisirChirurgieCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Saisie d'un cas chirurgical (EF-28, ADR 0051) : usager du tenant, type du catalogue désigné, heures bornées ; toutes les erreurs
 * en une fois. Le cas et l'inscription de l'usager au dépistage (écouteur de {@code ChirurgieEnregistree}, ADR 0048) sont validés
 * dans la même transaction : l'alerte suit par le flux de VM-10.
 */
public class SaisirChirurgieGestionnaire {

    public static final String REQUIS = "commun.validation.requis";
    public static final String PATIENT_INTROUVABLE = "decision.chirurgie.patient-introuvable";
    /** Usager provisoire quand l'identifiant manque : la validation est alors refusée, le cas n'est jamais enregistré. */
    private static final UUID ANONYME = new UUID(0, 0);

    /** Ce que la saisie lit : usagers du tenant et types de chirurgie. */
    public record Lectures(RepertoirePatients patients, TypesChirurgie types) {
    }

    /** Services transverses : transaction, publication, identifiants, horloge. */
    public record Services(UniteDeTravail unite, PublicateurEvenements publicateur, GenerateurIdentifiant generateur,
                           Horloge horloge) {
    }

    private final ChirurgieRepository chirurgies;
    private final Lectures lectures;
    private final Services services;

    public SaisirChirurgieGestionnaire(ChirurgieRepository chirurgies, Lectures lectures, Services services) {
        this.chirurgies = chirurgies;
        this.lectures = lectures;
        this.services = services;
    }

    public ChirurgieId traiter(SaisirChirurgieCommande commande) {
        Chirurgie chirurgie = valider(commande);
        return services.unite().executer(() -> {
            chirurgies.ajouter(chirurgie);
            services.publicateur().publier(chirurgie.evenement(services.horloge().maintenant()));
            return chirurgie.id();
        });
    }

    /** Toutes les erreurs en une fois : usager, champs exigés, puis règles du domaine sur les champs présents. */
    private Chirurgie valider(SaisirChirurgieCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        if (commande.patientId() == null) {
            erreurs.ajouter("patientId", REQUIS);
        } else if (!lectures.patients().existe(commande.locataire(), commande.patientId().toString())) {
            erreurs.ajouter("patientId", PATIENT_INTROUVABLE);
        }
        exiger(commande.typeChirurgie(), "typeChirurgie", erreurs);
        exiger(commande.incisionLe(), "incisionLe", erreurs);
        exiger(commande.finLe(), "finLe", erreurs);
        boolean complete = commande.typeChirurgie() != null && commande.incisionLe() != null && commande.finLe() != null;
        Optional<Chirurgie> chirurgie = complete ? erreurs.champ(() -> saisir(commande)) : Optional.empty();
        erreurs.verifier();
        return chirurgie.orElseThrow();
    }

    private Chirurgie saisir(SaisirChirurgieCommande commande) {
        List<String> types = lectures.types().types(commande.locataire()).stream().map(TypeChirurgieVue::code).toList();
        PatientRef patient = new PatientRef(commande.patientId() == null ? ANONYME : commande.patientId());
        return Chirurgie.saisir(new Chirurgie.Identite(new ChirurgieId(services.generateur().nouveau()), commande.locataire(), patient),
                new Chirurgie.Faits(commande.typeChirurgie(), commande.incisionLe(), commande.finLe(), Chirurgie.SAISIE),
                new Chirurgie.Saisie(new Signature(commande.auteur(), services.horloge().maintenant()), services.horloge().aujourdhui(),
                        types));
    }

    private static void exiger(Object valeur, String champ, ErreursValidation erreurs) {
        if (valeur == null) {
            erreurs.ajouter(champ, REQUIS);
        }
    }
}

package ca.vinaitsolution.vinamedic.microbiologie.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Paramètres de l'antibiogramme cumulé propres au tenant (VM-14, R-3 et R-8) : seuil minimal d'isolats et types de spécimen
 * de dépistage exclus du calcul. Aucune valeur n'est figée par le logiciel ; tant que rien n'est enregistré, le seuil de CLSI M39
 * (30) s'applique et aucun spécimen n'est exclu. Chaque définition est une nouvelle version (ajout seul), sur la version lue
 * (ADR 0040).
 */
public final class ParametresCumul {

    public static final String TROP_DE_SPECIMENS = "microbiologie.cumul.trop-de-specimens";
    public static final int SPECIMENS_MAXIMUM = 50;
    static final Revision JAMAIS_ENREGISTRES = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);

    private final LocataireId locataire;
    private Definition definition;
    private Revision revision;

    /** Seuil et spécimens de dépistage (valeurs du catalogue des spécimens du laboratoire), au plus 50. */
    public record Definition(SeuilIsolats seuil, Set<UUID> specimensDepistage) {

        public static final Definition PAR_DEFAUT = new Definition(SeuilIsolats.DEFAUT, Set.of());

        public Definition {
            Objects.requireNonNull(seuil, "seuil");
            if (specimensDepistage.size() > SPECIMENS_MAXIMUM) {
                throw ValidationEchouee.surLeChamp("specimensDepistage", TROP_DE_SPECIMENS);
            }
            specimensDepistage = Collections.unmodifiableSet(new LinkedHashSet<>(specimensDepistage));
        }
    }

    public ParametresCumul(LocataireId locataire, Definition definition, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.definition = Objects.requireNonNull(definition, "definition");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresCumul initiaux(LocataireId locataire) {
        return new ParametresCumul(locataire, Definition.PAR_DEFAUT, JAMAIS_ENREGISTRES);
    }

    /** Nouvelle définition, sur la version lue seulement. */
    public void redefinir(Definition nouvelle, Modification modification) {
        Objects.requireNonNull(nouvelle, "nouvelle");
        revision = revision.succeder(modification);
        definition = nouvelle;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Definition definition() {
        return definition;
    }

    public Revision revision() {
        return revision;
    }
}

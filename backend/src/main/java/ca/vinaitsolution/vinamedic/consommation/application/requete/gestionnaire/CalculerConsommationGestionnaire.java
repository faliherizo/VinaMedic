package ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.mappeur.ConsommationVueMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.port.SourcesConsommation;
import ca.vinaitsolution.vinamedic.consommation.application.mappeur.SourcesMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.requete.CalculerConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.application.validator.CriteresConsommationValidator;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.domaine.service.CalculConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Molecule;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.PeriodeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Presence;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.CatalogueDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calcul de la consommation (séquence S3, ADR 0047) : catalogue, administrations en vigueur des molécules retenues, présences et
 * conversions lues par les ports, puis calcul pur du domaine. Au-delà de {@value #LIGNES_SOURCES_MAXIMUM} administrations ou
 * présences, le calcul est refusé ({@link VolumeDepasse}), jamais tronqué.
 */
public class CalculerConsommationGestionnaire {

    public static final int LIGNES_SOURCES_MAXIMUM = 200_000;

    private final SourcesConsommation sources;
    private final RepertoireInstallations structure;

    public CalculerConsommationGestionnaire(SourcesConsommation sources, RepertoireInstallations structure) {
        this.sources = sources;
        this.structure = structure;
    }

    /** Toutes les lignes (l'API les pagine) : vue composée de quatre lectures bornées, 422 au-delà (ADR 0047, ADR 0050). */
    @LectureComposeeBornee(borne = "période ≤ 366 jours ; ≤ 200 000 administrations, ≤ 200 000 présences, ≤ 5 000 molécules, "
            + "≤ 200 conversions lues ; ≤ 10 000 lignes rendues")
    public ConsommationVue traiter(CalculerConsommationRequete requete) {
        DemandeConsommation demande = CriteresConsommationValidator.demande(requete.criteres());
        LocataireId locataire = requete.locataire();
        List<AntimicrobienDddVue> catalogue = catalogue(sources.catalogue().antimicrobiens(locataire));
        Map<String, Molecule> molecules = SourcesMappeur.molecules(catalogue);
        SourcesCalcul calcul = new SourcesCalcul(doses(locataire, demande, molecules), molecules,
                sources.conversions().table(locataire), presences(locataire, demande.periode()));
        return ConsommationVueMappeur.consommation(demande, CalculConsommation.calculer(demande, calcul),
                ConsommationVueMappeur.Libelles.de(catalogue, structure.installations(locataire), structure.unites(locataire)));
    }

    private List<Dose> doses(LocataireId locataire, DemandeConsommation demande, Map<String, Molecule> molecules) {
        boolean restreint = demande.filtres().restreintLesMolecules();
        Set<String> codes = restreint ? molecules.values().stream().filter(demande.filtres()::retient).map(Molecule::code)
                .collect(Collectors.toSet()) : Set.of();
        if (restreint && codes.isEmpty()) {
            return List.of();
        }
        PeriodeConsommation periode = demande.periode();
        LotAdministrationsVue lot = sources.administrations().enVigueur(locataire,
                new PeriodeAdministrationsVue(periode.du(), periode.au()), codes, LIGNES_SOURCES_MAXIMUM);
        if (lot.depasse()) {
            throw new VolumeDepasse();
        }
        return lot.elements().stream().map(SourcesMappeur::dose).toList();
    }

    /** Référentiel complet, ou refus : un référentiel tronqué fausserait les filtres de classe et la valorisation. */
    static List<AntimicrobienDddVue> catalogue(CatalogueDddVue lu) {
        if (lu.depasse()) {
            throw new VolumeDepasse();
        }
        return lu.elements();
    }

    private List<Presence> presences(LocataireId locataire, PeriodeConsommation periode) {
        LotPresencesVue lot = sources.presences().presences(locataire, PresencesUnites.Perimetre.toutes(),
                new PresencesUnites.Periode(periode.du().atStartOfDay(), periode.au().plusDays(1).atStartOfDay()),
                LIGNES_SOURCES_MAXIMUM);
        if (lot.depasse()) {
            throw new VolumeDepasse();
        }
        return lot.elements().stream().map(SourcesMappeur::presence).toList();
    }

}

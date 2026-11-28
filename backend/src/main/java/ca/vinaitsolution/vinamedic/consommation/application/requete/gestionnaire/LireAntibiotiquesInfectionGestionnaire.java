package ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.mappeur.ConsommationVueMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.mappeur.SourcesMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.requete.LireAntibiotiquesInfectionRequete;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.domaine.service.AntibiotiquesFenetres;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FenetreInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;

import java.util.List;
import java.util.Optional;

/**
 * Antibiotiques d'un usager avant et pendant un épisode infectieux (EF-26) : fenêtres validées, usager vérifié dans le tenant,
 * administrations en vigueur des deux fenêtres (au plus {@value #ADMINISTRATIONS_MAXIMUM}), mêmes règles de DDD que le calcul.
 */
public class LireAntibiotiquesInfectionGestionnaire {

    public static final int ADMINISTRATIONS_MAXIMUM = 5_000;

    private final RepertoirePatients patients;
    private final CatalogueDdd catalogue;
    private final AdministrationsAntimicrobiens administrations;
    private final ConversionUniteLecture conversions;

    public LireAntibiotiquesInfectionGestionnaire(RepertoirePatients patients, CatalogueDdd catalogue,
                                                  AdministrationsAntimicrobiens administrations,
                                                  ConversionUniteLecture conversions) {
        this.patients = patients;
        this.catalogue = catalogue;
        this.administrations = administrations;
        this.conversions = conversions;
    }

    /** Vide si l'usager est inconnu du tenant (dont celui d'un autre tenant). */
    public Optional<AntibiotiquesInfectionVue> traiter(LireAntibiotiquesInfectionRequete requete) {
        FenetreInfection fenetre = new FenetreInfection(requete.fenetre().episodeLe(), requete.fenetre().joursAvant(),
                requete.fenetre().joursPendant());
        LocataireId locataire = requete.locataire();
        if (!patients.existe(locataire, requete.patientId())) {
            return Optional.empty();
        }
        LotAdministrationsVue lot = administrations.duPatient(locataire, requete.patientId(),
                new PeriodeAdministrationsVue(fenetre.avant().du(), fenetre.pendant().au()), ADMINISTRATIONS_MAXIMUM);
        if (lot.depasse()) {
            throw new VolumeDepasse();
        }
        List<AntimicrobienDddVue> antimicrobiens = CalculerConsommationGestionnaire.catalogue(catalogue.antimicrobiens(locataire));
        SourcesCalcul sources = new SourcesCalcul(lot.elements().stream().map(SourcesMappeur::dose).toList(),
                SourcesMappeur.molecules(antimicrobiens), conversions.table(locataire), List.of());
        return Optional.of(ConsommationVueMappeur.antibiotiques(AntibiotiquesFenetres.autourDe(fenetre, sources),
                ConsommationVueMappeur.Libelles.de(antimicrobiens, List.of(), List.of())));
    }
}

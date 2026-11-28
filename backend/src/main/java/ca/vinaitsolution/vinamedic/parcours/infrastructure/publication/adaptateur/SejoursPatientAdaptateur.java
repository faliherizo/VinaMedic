package ca.vinaitsolution.vinamedic.parcours.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourPublieVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.depot.SejourDepot;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur.ParcoursPersistanceMappeur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Implémente le port publié dans la portée du tenant (Spring Data JPA, ADR 0009) : chevauchement filtré en SQL (aucune troncature
 * silencieuse), sortie effective recalculée par l'agrégat (une sortie annulée n'en est pas une).
 */
@Component
public class SejoursPatientAdaptateur implements SejoursPatient {

    private static final Pattern UUID_TEXTE = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final SejourDepot depot;
    private final PorteeLocataire portee;

    public SejoursPatientAdaptateur(SejourDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<SejourPublieVue> chevauchant(LocataireId locataire, String patientId, LocalDate du, LocalDate au) {
        if (patientId == null || !UUID_TEXTE.matcher(patientId).matches()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return depot.chevauchant(locataire.valeur(), UUID.fromString(patientId), du.atStartOfDay(), au.plusDays(1).atStartOfDay())
                .stream().map(ligne -> vue(ParcoursPersistanceMappeur.sejour(ligne)))
                .filter(sejour -> sejour.chevauche(du, au)).toList();
    }

    /** L'admission est le premier mouvement du séjour (jamais annulable). */
    private static SejourPublieVue vue(Sejour sejour) {
        return new SejourPublieVue(sejour.id().valeur(), sejour.contexte().installation().valeur(),
                sejour.historique().mouvements().getFirst().debut(), sejour.sortie());
    }
}

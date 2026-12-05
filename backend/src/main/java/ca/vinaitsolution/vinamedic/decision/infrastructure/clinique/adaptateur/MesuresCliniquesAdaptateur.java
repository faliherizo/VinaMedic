package ca.vinaitsolution.vinamedic.decision.infrastructure.clinique.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.MesuresCliniques;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Mesures suivies par les ports publiés de {@code laboratoire} et {@code referentiel} (VM-17, ADR 0048) : l'analyse reçue (valeur du
 * catalogue désigné pour {@value ResultatsPatient#ROLE_ANALYSES_SUIVIES}) est traduite en son code ; une valeur non numérique
 * (« &lt;5 ») ou une analyse absente du catalogue n'est pas retenue. Prélèvement et réception sur les mêmes jours civils, dans le
 * fuseau de la plateforme.
 */
@Component
public class MesuresCliniquesAdaptateur implements MesuresCliniques {

    static final int LIMITE = 1000;

    private final ResultatsPatient resultats;
    private final DesignationsCatalogues designations;
    private final ValeursCatalogue valeurs;
    private final ZoneId fuseau;

    public MesuresCliniquesAdaptateur(ResultatsPatient resultats, DesignationsCatalogues designations, ValeursCatalogue valeurs,
                                      @Value("${vinamedic.fuseau-horaire}") ZoneId fuseau) {
        this.resultats = resultats;
        this.designations = designations;
        this.valeurs = valeurs;
        this.fuseau = fuseau;
    }

    @Override
    public List<MesureSuivie> recentes(LocataireId locataire, PatientRef patient, LocalDate jour) {
        Optional<UUID> catalogue = designations.designe(locataire, ResultatsPatient.ROLE_ANALYSES_SUIVIES);
        if (catalogue.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> codes = valeurs.valeurs(locataire, catalogue.get().toString()).stream()
                .collect(Collectors.toMap(ValeurCatalogueVue::id, ValeurCatalogueVue::code, (premier, second) -> premier));
        LocalDate debut = jour.minusDays(FENETRE_JOURS);
        PeriodeResultatsVue periode = new PeriodeResultatsVue(debut.atStartOfDay(), jour.plusDays(1).atStartOfDay(),
                debut.atStartOfDay(fuseau).toInstant(), jour.plusDays(1).atStartOfDay(fuseau).toInstant());
        return resultats.mesures(locataire, patient.valeur().toString(), periode, LIMITE).stream()
                .filter(mesure -> mesure.nombre() != null && codes.containsKey(mesure.analyse()))
                .map(mesure -> mesure(mesure, codes.get(mesure.analyse()))).toList();
    }

    private static MesureSuivie mesure(MesurePublieeVue mesure, String code) {
        return new MesureSuivie(code, mesure.nombre(), mesure.unite().orElse(""), mesure.preleveLe());
    }
}

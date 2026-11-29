package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.ResumesAlertes;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.ResumeAlertesVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** Doublure du port publié des résumés d'alertes (VM-09), lue sur la doublure des alertes. */
public final class ResumesAlertesMemoire implements ResumesAlertes {

    private static final Set<String> OUVERTES = Set.of("NOUVELLE", "VUE", "REPORTEE");
    private static final Pattern FORME_UUID = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final AlertesMemoire alertes;

    public ResumesAlertesMemoire(AlertesMemoire alertes) {
        this.alertes = alertes;
    }

    @Override
    public Map<UUID, ResumeAlertesVue> ouvertes(LocataireId locataire, Set<String> patients, LocalDate jour) {
        if (patients.size() > BORNE) {
            throw new IllegalArgumentException("trop d'usagers");
        }
        Map<UUID, ResumeAlertesVue> resumes = new HashMap<>();
        patients.stream().filter(texte -> texte != null && FORME_UUID.matcher(texte).matches()).map(UUID::fromString)
                .forEach(patient -> resume(locataire, patient, jour).ifPresent(resume -> resumes.put(patient, resume)));
        return Map.copyOf(resumes);
    }

    private Optional<ResumeAlertesVue> resume(LocataireId locataire, UUID patient, LocalDate jour) {
        List<AlerteVue> ouvertes = alertes.lister(locataire, new CriteresAlertes(Optional.empty(), Optional.empty(), false,
                Optional.of(new PatientRef(patient)), jour, new Pagination(1, Pagination.TAILLE_MAXIMALE))).elements().stream()
                .filter(alerte -> OUVERTES.contains(alerte.etat())).toList();
        return ouvertes.stream().min(Comparator.comparingInt(AlerteVue::prioriteRang).thenComparing(AlerteVue::prioriteCode))
                .map(haute -> new ResumeAlertesVue(ouvertes.size(), (int) ouvertes.stream().filter(AlerteVue::estNouvelleDuJour).count(),
                        haute.prioriteCode(), haute.prioriteRang()));
    }
}

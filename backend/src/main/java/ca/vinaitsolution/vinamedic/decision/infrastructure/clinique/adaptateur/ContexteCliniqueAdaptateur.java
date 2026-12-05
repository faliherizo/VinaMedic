package ca.vinaitsolution.vinamedic.decision.infrastructure.clinique.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.MesuresCliniques;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ResultatAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammePublieVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PeriodePrelevementVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Contexte clinique constitué par les ports publiés (types neutres) de {@code pharmacie} et {@code microbiologie} (ADR 0048) :
 * les {@value #PAGES_MAXIMUM} dernières pages d'administrations en vigueur de l'horizon (les plus récentes comptent), restreintes
 * aux molécules sous surveillance le jour de l'évaluation (EF-24) ; au plus {@value #ANTIBIOGRAMMES_MAXIMUM} antibiogrammes ; les
 * chirurgies non annulées du même horizon (VM-11, port {@code ActesChirurgicaux} du module) ; les mesures suivies récentes (VM-17).
 */
@Component
public class ContexteCliniqueAdaptateur implements ContexteClinique {

    static final int PAGES_MAXIMUM = 20;
    static final int ANTIBIOGRAMMES_MAXIMUM = 1000;

    private final AdministrationsPatient administrations;
    private final ReferentielAntimicrobiens referentiel;
    private final HistoriqueAntibiogrammes antibiogrammes;
    private final ActesChirurgicaux actes;
    private final MesuresCliniques mesures;

    /** Ports publiés de la pharmacie : administrations en vigueur et référentiel des antimicrobiens. */
    public record Pharmacie(AdministrationsPatient administrations, ReferentielAntimicrobiens referentiel) {
    }

    public ContexteCliniqueAdaptateur(Pharmacie pharmacie, HistoriqueAntibiogrammes antibiogrammes, ActesChirurgicaux actes,
                                      MesuresCliniques mesures) {
        this.administrations = pharmacie.administrations();
        this.referentiel = pharmacie.referentiel();
        this.antibiogrammes = antibiogrammes;
        this.actes = actes;
        this.mesures = mesures;
    }

    @Override
    public ContexteUsager contexte(LocataireId locataire, PatientRef patient, LocalDate jour) {
        String usager = patient.valeur().toString();
        List<AdministrationPublieeVue> recues = administrations(locataire, usager, jour);
        Map<String, Optional<String>> classeAtc = new HashMap<>();
        recues.stream().map(AdministrationPublieeVue::antimicrobienCode).distinct()
                .forEach(code -> classeAtc.put(code, referentiel.estSousSurveillance(locataire, code, jour)
                        ? referentiel.parCode(locataire, code).map(AntimicrobienPublieVue::codeAtc) : Optional.empty()));
        List<Prise> prises = recues.stream().filter(administration -> classeAtc.get(administration.antimicrobienCode()).isPresent())
                .map(administration -> new Prise(administration.antimicrobienCode(),
                        classeAtc.get(administration.antimicrobienCode()).orElseThrow(), administration.voie(), administration.administreeLe(),
                        administration.quantite(), administration.unite())).toList();
        List<ResultatAntibiogramme> resultats = antibiogrammes.duPatient(locataire, usager,
                        new PeriodePrelevementVue(jour.minusDays(HORIZON_JOURS).atStartOfDay(), jour.plusDays(1).atStartOfDay()),
                        ANTIBIOGRAMMES_MAXIMUM).stream().map(ContexteCliniqueAdaptateur::resultat).toList();
        return new ContexteUsager(patient, jour, prises, resultats,
                actes.recents(locataire, patient, jour.minusDays(HORIZON_JOURS), jour), mesures.recentes(locataire, patient, jour));
    }

    private List<AdministrationPublieeVue> administrations(LocataireId locataire, String usager, LocalDate jour) {
        PeriodeAdministrationsVue periode = new PeriodeAdministrationsVue(jour.minusDays(HORIZON_JOURS), jour);
        Page<AdministrationPublieeVue> premiere = administrations.enVigueur(locataire, usager, periode,
                new Pagination(1, Pagination.TAILLE_MAXIMALE));
        int derniere = (int) premiere.totalPages();
        int debut = Math.max(1, derniere - PAGES_MAXIMUM + 1);
        List<AdministrationPublieeVue> retenues = new ArrayList<>(debut == 1 ? premiere.elements() : List.of());
        IntStream.rangeClosed(Math.max(2, debut), derniere).forEach(page -> retenues.addAll(administrations.enVigueur(locataire,
                usager, periode, new Pagination(page, Pagination.TAILLE_MAXIMALE)).elements()));
        return retenues;
    }

    private static ResultatAntibiogramme resultat(AntibiogrammePublieVue antibiogramme) {
        return new ResultatAntibiogramme(antibiogramme.preleveLe(), antibiogramme.statut(), antibiogramme.sensibilites().stream()
                .collect(Collectors.toMap(AntibiogrammeVue.SensibiliteVue::antimicrobien,
                        AntibiogrammeVue.SensibiliteVue::interpretation, (premiere, seconde) -> premiere)));
    }
}

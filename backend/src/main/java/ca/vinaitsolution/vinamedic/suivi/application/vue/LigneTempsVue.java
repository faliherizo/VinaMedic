package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne du temps composée à la lecture (VM-08, ADR 0049) : séjours, antibiotiques, cultures et analyses suivies d'un usager sur une
 * fenêtre de jours, chaque élément daté au jour civil près. Aucune donnée n'est copiée : la vue n'existe que le temps de la requête.
 */
public record LigneTempsVue(UUID patient, LocalDate du, LocalDate au, List<SejourVue> sejours, List<AntibiotiqueVue> antibiotiques,
                            List<CultureVue> cultures, List<AnalyseVue> analyses) {

    public LigneTempsVue {
        sejours = List.copyOf(sejours);
        antibiotiques = List.copyOf(antibiotiques);
        cultures = List.copyOf(cultures);
        analyses = List.copyOf(analyses);
    }

    /** Valeur nommée : identifiant de la valeur de catalogue, code, abréviation et libellés par langue (vides si retirée). */
    public record LibelleVue(Optional<UUID> id, Optional<String> code, Optional<String> abreviation, Map<String, String> libelles) {

        public LibelleVue {
            libelles = Map.copyOf(libelles);
        }
    }

    /** Séjour : admission et sortie effective, avec leur jour. */
    public record SejourVue(UUID id, LocalDateTime admisLe, LocalDate jourAdmission, Optional<LocalDateTime> sortiLe,
                            Optional<LocalDate> jourSortie) {
    }

    /** Antibiotique (molécule × voie) sur une période continue bornée à la fenêtre. */
    public record AntibiotiqueVue(LibelleVue antimicrobien, String voie, LocalDate debut, LocalDate fin, boolean commenceAvant,
                                  boolean continueApres, List<JourAdministreVue> jours) {

        public AntibiotiqueVue {
            jours = List.copyOf(jours);
        }
    }

    /** Doses en vigueur d'un jour, par unité. */
    public record JourAdministreVue(LocalDate jour, int nombre, BigDecimal quantiteTotale, String unite) {
    }

    /** Culture : spécimen, prélèvement, versions reçues et isolats de l'antibiogramme (version courante). */
    public record CultureVue(UUID resultat, LibelleVue specimen, LocalDateTime preleveLe, LocalDate jourPrelevement,
                             List<VersionCultureVue> versions, List<IsolatVue> isolats) {

        public CultureVue {
            versions = List.copyOf(versions);
            isolats = List.copyOf(isolats);
        }
    }

    /** Version reçue d'une culture, datée du jour de sa réception. */
    public record VersionCultureVue(int numero, String statut, Instant recuLe, LocalDate jourReception,
                                    List<LibelleVue> organismes) {

        public VersionCultureVue {
            organismes = List.copyOf(organismes);
        }
    }

    /** Isolat de l'antibiogramme rattaché à la culture. */
    public record IsolatVue(LibelleVue organisme, String statut, int version, List<SensibiliteVue> sensibilites) {

        public IsolatVue {
            sensibilites = List.copyOf(sensibilites);
        }
    }

    /** Interprétation S, I ou R d'un antimicrobien. */
    public record SensibiliteVue(LibelleVue antimicrobien, String interpretation) {
    }

    /** Série d'une analyse suivie (FSC, CRP, créatinine, dosage…), dans l'ordre du catalogue désigné par le tenant. */
    public record AnalyseVue(LibelleVue analyse, List<MesureVue> mesures) {

        public AnalyseVue {
            mesures = List.copyOf(mesures);
        }
    }

    /** Mesure de la version courante d'un résultat, datée du jour du prélèvement. */
    public record MesureVue(UUID resultat, LocalDateTime preleveLe, LocalDate jour, String valeur, BigDecimal nombre,
                            Optional<String> unite, String statut) {
    }
}

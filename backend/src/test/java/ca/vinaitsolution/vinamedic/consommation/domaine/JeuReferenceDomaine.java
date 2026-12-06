package ca.vinaitsolution.vinamedic.consommation.domaine;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AxeRegroupement;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DddDatee;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FiltresConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Indicateurs;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Lieu;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Molecule;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.PeriodeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Presence;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Jeu de référence de la fiche VM-07 §9, en mémoire : installation H1, unités A et B (identifiants ordonnés : A avant B),
 * usagers P1 à P4, période du 2026-07-01 au 2026-07-10. Les administrations sont celles que la pharmacie rend en vigueur :
 * l'annulée (n° 18) n'y figure pas, la remplacée (n° 6) y figure par sa remplaçante (1 250 mg).
 */
final class JeuReferenceDomaine {

    static final UUID H1 = uuid("01");
    static final UUID H2 = uuid("02");
    static final UUID A = uuid("0a");
    static final UUID B = uuid("0b");
    static final UUID C = uuid("0c");
    static final UUID P1 = uuid("11");
    static final UUID P2 = uuid("12");
    static final UUID P3 = uuid("13");
    static final UUID P4 = uuid("14");
    static final UUID P5 = uuid("15");
    static final UUID S1 = uuid("21");
    static final UUID S2 = uuid("22");
    static final UUID S3 = uuid("23");
    static final UUID S5 = uuid("25");
    static final Lieu LIEU_A = new Lieu(H1, A);
    static final Lieu LIEU_B = new Lieu(H1, B);
    static final Lieu LIEU_C = new Lieu(H2, C);
    static final PeriodeConsommation PERIODE = new PeriodeConsommation(LocalDate.parse("2026-07-01"),
            LocalDate.parse("2026-07-10"));
    static final TableConversions CONVERSIONS = new TableConversions(List.of(
            new TableConversions.Conversion("MG", "G", new BigDecimal("0.001"))));

    private JeuReferenceDomaine() {
    }

    static UUID uuid(String suffixe) {
        return UUID.fromString("00000000-0000-4000-8000-0000000000" + suffixe);
    }

    /** Référentiel : DDD AMOX PO révisée le 2026-07-06 (1 g, puis 1,5 g) ; FOSFO sans DDD. */
    static Map<String, Molecule> molecules() {
        return parCode(List.of(
                molecule("PIP-TAZO", "J01CR05", ddd("IV 14 G 2020-01-01")),
                molecule("VANCO", "J01XA01", ddd("IV 2 G 2020-01-01")),
                molecule("AMOX", "J01CA04", ddd("PO 1 G 2020-01-01", "PO 1.5 G 2026-07-06", "IV 3 G 2020-01-01")),
                molecule("CEFTRI", "J01DD04", ddd("IV 2 G 2020-01-01")),
                molecule("FOSFO", "J01XX01", List.of())));
    }

    /** Contre-épreuve : la DDD AMOX PO de 1 g appliquée à tort à toute la période. */
    static Map<String, Molecule> moleculesSansRevision() {
        Map<String, Molecule> molecules = new HashMap<>(molecules());
        molecules.put("AMOX", molecule("AMOX", "J01CA04", ddd("PO 1 G 2020-01-01", "IV 3 G 2020-01-01")));
        return molecules;
    }

    static SourcesCalcul sources() {
        return sources(molecules());
    }

    static SourcesCalcul sources(Map<String, Molecule> molecules) {
        return new SourcesCalcul(doses(), molecules, CONVERSIONS, presences());
    }

    static List<Presence> presences() {
        return List.of(
                presence(S1, P1, LIEU_A, "2026-06-29T10:00/2026-07-04T14:00"),
                presence(S1, P1, LIEU_B, "2026-07-04T14:00/2026-07-08T11:00"),
                presence(S2, P2, LIEU_B, "2026-07-02T08:00/"),
                presence(S3, P3, LIEU_A, "2026-07-05T20:00/2026-07-12T10:00"));
    }

    static List<Dose> doses() {
        return List.of(
                doseDuSejour(P1, S1, "2026-07-01T08:00", "PIP-TAZO 4 G IV"),
                doseDuSejour(P1, S1, "2026-07-01T16:00", "PIP-TAZO 4 G IV"),
                doseDuSejour(P1, S1, "2026-07-02T08:00", "PIP-TAZO 4 G IV"),
                doseDuSejour(P1, S1, "2026-07-04T09:00", "VANCO 1000 MG IV"),
                dose(P1, "2026-07-04T21:00", "VANCO 1000 MG IV"),
                dose(P1, "2026-07-05T09:00", "VANCO 1250 MG IV"),
                dose(P1, "2026-07-06T09:00", "AMOX 500 MG PO"),
                dosesDeP2().get(0), dosesDeP2().get(1), dosesDeP2().get(2), dosesDeP2().get(3), dosesDeP2().get(4),
                dosesDeP2().get(5), dosesDeP2().get(6),
                dose(P3, "2026-07-06T08:00", "CEFTRI 2 G IV"),
                dose(P3, "2026-07-07T08:00", "CEFTRI 2 G IV"),
                dose(P3, "2026-07-09T08:00", "AMOX 1 G IV"),
                dose(P3, "2026-07-11T08:00", "CEFTRI 2 G IV"),
                dose(P4, "2026-07-03T12:00", "CEFTRI 1 G IV"));
    }

    /** Administrations de P2 (n° 8 à 14), servant aussi au cas EF-26. */
    static List<Dose> dosesDeP2() {
        return List.of(
                dose(P2, "2026-07-03T10:00", "AMOX 1 G PO"),
                dose(P2, "2026-07-03T22:00", "AMOX 1 G PO"),
                dose(P2, "2026-07-06T10:00", "AMOX 1 G PO"),
                dose(P2, "2026-07-07T10:00", "AMOX 1.5 G PO"),
                dose(P2, "2026-07-07T10:00", "FOSFO 4 G IV"),
                dose(P2, "2026-07-08T09:00", "PIP-TAZO 4 G IV"),
                dose(P2, "2026-07-08T17:00", "PIP-TAZO 100 ML IV"));
    }

    static DemandeConsommation demande(FiltresConsommation filtres, AxeRegroupement... axes) {
        return new DemandeConsommation(PERIODE, filtres, axes.length == 0 ? Set.of() : EnumSet.copyOf(Arrays.asList(axes)));
    }

    static FiltresConsommation unites(UUID... unites) {
        return new FiltresConsommation(Set.of(), Set.of(unites), Set.of(), Set.of(), Set.of(), Set.of());
    }

    static FiltresConsommation installations(UUID... installations) {
        return new FiltresConsommation(Set.of(installations), Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
    }

    static FiltresConsommation molecules(String... codes) {
        return new FiltresConsommation(Set.of(), Set.of(), Set.of(codes), Set.of(), Set.of(), Set.of());
    }

    static FiltresConsommation classes(String... prefixes) {
        return new FiltresConsommation(Set.of(), Set.of(), Set.of(), Set.of(prefixes), Set.of(), Set.of());
    }

    static FiltresConsommation voies(String... voies) {
        return new FiltresConsommation(Set.of(), Set.of(), Set.of(), Set.of(), Set.of(voies), Set.of());
    }

    /** « ddd dot lot ddd/1000 dot/1000 lot/1000 administrations sansDdd » ; un taux « - » est absent. */
    static Indicateurs indicateurs(String attendu) {
        String[] valeurs = attendu.split(" ");
        return new Indicateurs(new BigDecimal(valeurs[0]), Long.parseLong(valeurs[1]), Long.parseLong(valeurs[2]),
                new Indicateurs.Taux1000(taux(valeurs[3]), taux(valeurs[4]), taux(valeurs[5])), Long.parseLong(valeurs[6]),
                Long.parseLong(valeurs[7]));
    }

    /** « MOLECULE quantité UNITE VOIE », hors séjour transmis. */
    static Dose dose(UUID patient, String instant, String produit) {
        return new Dose(patient, Optional.empty(), produit(produit), LocalDateTime.parse(instant));
    }

    static Dose doseDuSejour(UUID patient, UUID sejour, String instant, String produit) {
        return new Dose(patient, Optional.of(sejour), produit(produit), LocalDateTime.parse(instant));
    }

    /** « début/fin » ; fin vide : présence en cours. */
    static Presence presence(UUID sejour, UUID patient, Lieu lieu, String intervalle) {
        String[] bornes = intervalle.split("/", -1);
        Optional<LocalDateTime> fin = bornes[1].isEmpty() ? Optional.empty() : Optional.of(LocalDateTime.parse(bornes[1]));
        return new Presence(sejour, patient, lieu, LocalDateTime.parse(bornes[0]), fin);
    }

    static Molecule molecule(String code, String codeAtc, List<DddDatee> ddd) {
        return new Molecule(code, Optional.of(codeAtc), Optional.of(codeAtc.substring(0, 5)), ddd);
    }

    /** « VOIE quantité UNITE effet » par DDD. */
    static List<DddDatee> ddd(String... references) {
        return Arrays.stream(references).map(reference -> reference.split(" "))
                .map(champs -> new DddDatee(champs[0], new BigDecimal(champs[1]), champs[2], LocalDate.parse(champs[3])))
                .toList();
    }

    /** {@code nombre} molécules distinctes, une administration chacune, pour un usager présent toute la période. */
    static SourcesCalcul volumineux(int nombre) {
        List<Dose> doses = new ArrayList<>();
        for (int rang = 0; rang < nombre; rang++) {
            doses.add(dose(P1, "2026-07-02T08:00", String.format("M%05d 1 G IV", rang)));
        }
        return new SourcesCalcul(doses, Map.of(), TableConversions.vide(),
                List.of(presence(S1, P1, LIEU_A, "2026-07-01T00:00/")));
    }

    static Map<String, Molecule> parCode(List<Molecule> molecules) {
        return molecules.stream().collect(Collectors.toMap(Molecule::code, Function.identity()));
    }

    private static Dose.Produit produit(String produit) {
        String[] champs = produit.split(" ");
        return new Dose.Produit(champs[0], champs[3], new BigDecimal(champs[1]), champs[2]);
    }

    private static Optional<BigDecimal> taux(String valeur) {
        return "-".equals(valeur) ? Optional.empty() : Optional.of(new BigDecimal(valeur));
    }
}

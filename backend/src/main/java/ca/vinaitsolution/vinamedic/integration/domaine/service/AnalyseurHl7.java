package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ContexteCliniqueTransmis;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdt;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOrdonnance;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.PatientTransmis;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.champ;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.composantes;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.premiere;

/**
 * Analyse des sous-ensembles ADT (ST-01), ORU (ST-01 bis) et pharmacie (RAS, RDE, RDS : VM-04) de HL7 v2, sans bibliothèque
 * tierce (ADR de ST-01 et ST-01 bis). Un message sans MSH-9 pris en charge, sans MSH-10 ou sans PID est illisible ; un ADT exige aussi PV1-19.
 */
public final class AnalyseurHl7 {

    public static final String ILLISIBLE = "integration.message.illisible";
    static final int LONGUEUR_CONTROLE = 50;
    static final int LONGUEUR_EVENEMENT = 10;
    static final int CODE_MAXIMAL = 20;
    static final int LIBELLE_MAXIMAL = 250;
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private AnalyseurHl7() {
    }

    /** En-tête commun : type (MSH-9.1), événement (MSH-9.2), contrôle (MSH-10). */
    record Entete(String type, String evenement, String controle) {
    }

    public static MessageHl7 analyser(String brut) {
        SegmentsHl7 segments = SegmentsHl7.decouper(brut);
        Entete entete = entete(segments.exiger("MSH"));
        return switch (entete.type()) {
            case "ADT" -> adt(entete, segments);
            case "ORU" -> AnalyseurOru.analyser(entete, segments);
            case "RAS" -> AnalyseurPharmacie.analyser(entete, segments);
            case "RDE", "RDS" -> new MessageOrdonnance(entete.type(), entete.evenement(), entete.controle());
            default -> throw illisible();
        };
    }

    private static Entete entete(String[] msh) {
        String[] type = composantes(champ(msh, 8));
        String controle = champ(msh, 9);
        if (type.length < 2 || type[1].isEmpty() || type[1].length() > LONGUEUR_EVENEMENT || controle.isEmpty()
                || controle.length() > LONGUEUR_CONTROLE) {
            throw illisible();
        }
        return new Entete(type[0], type[1], controle);
    }

    private static MessageAdt adt(Entete entete, SegmentsHl7 segments) {
        String[] pid = segments.exiger("PID");
        String[] pv1 = segments.exiger("PV1");
        String numero = premiere(pv1, 19);
        if (numero.isEmpty()) {
            throw illisible();
        }
        LocalDateTime moment = moment(entete.evenement(), pv1, segments.premier("EVN"));
        String unite = premiere(pv1, 3);
        return new MessageAdt(entete.evenement(), entete.controle(), patient(pid),
                new MessageAdt.Visite(numero, unite.isEmpty() ? Optional.empty() : Optional.of(unite), moment, contexte(segments, pv1)));
    }

    /** ST-16 a : contexte clinique de la visite ; champs ou segments absents laissent la valeur absente (jamais devinée). */
    static ContexteCliniqueTransmis contexte(SegmentsHl7 segments, String[] pv1) {
        return new ContexteCliniqueTransmis(medecin(composantes(champ(pv1, 7))), nonVide(premiere(pv1, 10), CODE_MAXIMAL),
                segments.premier("PV2").flatMap(pv2 -> nonVide(premiere(pv2, 3), CODE_MAXIMAL)), diagnostic(segments));
    }

    private static Optional<ContexteCliniqueTransmis.Medecin> medecin(String[] xcn) {
        String nom = String.join(" ", Arrays.stream(new String[] {xcn.length > 2 ? xcn[2] : "", xcn.length > 1 ? xcn[1] : ""})
                .filter(partie -> !partie.isBlank()).toList());
        return nonVide(xcn[0], CODE_MAXIMAL).map(code -> new ContexteCliniqueTransmis.Medecin(code, borner(nom, LIBELLE_MAXIMAL)));
    }

    /** DG1 de type A (DG1-6), à défaut le premier DG1 ; code, libellé et système de DG1-3. */
    private static Optional<ContexteCliniqueTransmis.Diagnostic> diagnostic(SegmentsHl7 segments) {
        List<String[]> dg1 = segments.tous().stream().filter(segment -> "DG1".equals(segment[0])).toList();
        Optional<String[]> retenu = dg1.stream().filter(segment -> "A".equals(premiere(segment, 6))).findFirst()
                .or(() -> dg1.stream().findFirst());
        return retenu.map(segment -> composantes(champ(segment, 3))).flatMap(ce -> nonVide(ce[0], CODE_MAXIMAL)
                .map(code -> new ContexteCliniqueTransmis.Diagnostic(code, borner(ce.length > 1 ? ce[1] : "", LIBELLE_MAXIMAL),
                        borner(ce.length > 2 ? ce[2] : "", CODE_MAXIMAL))));
    }

    private static Optional<String> nonVide(String valeur, int longueur) {
        return Optional.of(valeur.trim()).filter(texte -> !texte.isEmpty()).map(texte -> borner(texte, longueur));
    }

    private static String borner(String valeur, int longueur) {
        return valeur.length() <= longueur ? valeur : valeur.substring(0, longueur);
    }

    static PatientTransmis patient(String[] pid) {
        String[] nom = composantes(champ(pid, 5));
        List<PatientTransmis.Identifiant> identifiants = Arrays.stream(champ(pid, 3).split("~"))
                .map(SegmentsHl7::composantes).filter(identifiant -> !identifiant[0].isEmpty())
                .map(identifiant -> new PatientTransmis.Identifiant(identifiant[0],
                        identifiant.length > 4 ? identifiant[4] : ""))
                .toList();
        String sexe = premiere(pid, 8);
        return new PatientTransmis(nom[0], nom.length > 1 ? nom[1] : "", naissance(champ(pid, 7)), identifiants,
                sexe.isEmpty() ? Optional.empty() : Optional.of(sexe));
    }

    /** PID-7 : facultative ; présente mais malformée, le message est illisible (jamais de date devinée). */
    private static Optional<LocalDate> naissance(String champ) {
        if (champ.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(champ.substring(0, Math.min(champ.length(), 8)), JOUR));
        } catch (DateTimeParseException exception) {
            throw illisible();
        }
    }

    /** Admission et inscription (A01, A04) : PV1-44 ; sortie : PV1-45 ; à défaut (et pour les autres événements), EVN-2. */
    private static LocalDateTime moment(String evenement, String[] pv1, Optional<String[]> evn) {
        String propre = switch (evenement) {
            case "A01", "A04" -> champ(pv1, 44);
            case "A03" -> champ(pv1, 45);
            default -> "";
        };
        return horodatage(propre.isEmpty() ? evn.map(segment -> champ(segment, 2)).orElse("") : propre);
    }

    /** Horodatage HL7 à la minute au moins (AAAAMMJJHHMM…) ; absent ou malformé, le message est illisible. */
    static LocalDateTime horodatage(String valeur) {
        if (valeur.length() < 12) {
            throw illisible();
        }
        try {
            return LocalDateTime.parse(valeur.substring(0, 12), MINUTE);
        } catch (DateTimeParseException exception) {
            throw illisible();
        }
    }

    static ValidationEchouee illisible() {
        return ValidationEchouee.surLeChamp("message", ILLISIBLE);
    }
}

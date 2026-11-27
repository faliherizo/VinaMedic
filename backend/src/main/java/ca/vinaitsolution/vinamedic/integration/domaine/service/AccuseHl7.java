package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.IssueReception;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Optional;

/**
 * Accusé HL7 v2 en mode original (ST-15 règle 5, ADR 0030) : en-tête du message reçu lu sans exigence (un message illisible reçoit aussi
 * son accusé), applications et établissements inversés, MSA-2 = MSH-10 reçu (vide s'il est illisible), motif stable en MSA-3 et, à
 * partir de la version 2.5, dans ERR-3. Les valeurs reprises du message sont débarrassées des séparateurs et bornées : aucune ne
 * peut injecter un champ ou un segment dans l'accusé.
 */
public final class AccuseHl7 {

    static final String VERSION_PAR_DEFAUT = "2.5";
    static final String TRAITEMENT_PAR_DEFAUT = "P";
    static final int LONGUEUR_REPRISE = 180;
    private static final String SEPARATEURS = "|^~\\&";
    private static final String ERREUR_APPLICATIVE = "207";
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);

    private AccuseHl7() {
    }

    /** Valeurs de l'en-tête reçu reprises dans l'accusé, déjà neutralisées ; vides si le message n'a pas d'en-tête lisible. */
    public record EnteteRecu(String application, String etablissement, String destinataire, String etablissementDestinataire,
                             String evenement, String controle, String traitement, String version) {

        public static final EnteteRecu VIDE = new EnteteRecu("", "", "", "", "", "", "", "");
    }

    /** Identifiant de contrôle (MSH-10) et moment de l'accusé, fournis par l'appelant (générateur et horloge injectés). */
    public record Emission(String controle, Instant moment) {
    }

    /** En-tête lu sans exigence : premier segment « MSH| » ; un autre séparateur de champ n'est pas pris en charge (ADR de ST-01). */
    public static EnteteRecu entete(String brut) {
        return Arrays.stream(Optional.ofNullable(brut).orElse("").split("[\\r\\n]+")).filter(ligne -> ligne.startsWith("MSH|")).findFirst()
                .map(ligne -> ligne.split("\\|", -1)).map(AccuseHl7::entete).orElse(EnteteRecu.VIDE);
    }

    private static EnteteRecu entete(String[] msh) {
        String controle = champ(msh, 9);
        return new EnteteRecu(neutre(champ(msh, 2)), neutre(champ(msh, 3)), neutre(champ(msh, 4)), neutre(champ(msh, 5)),
                borne(neutre(premiere(champ(msh, 8), 1)), AnalyseurHl7.LONGUEUR_EVENEMENT),
                controle.length() > AnalyseurHl7.LONGUEUR_CONTROLE ? "" : neutre(controle), neutre(premiere(champ(msh, 10), 0)),
                neutre(premiere(champ(msh, 11), 0)));
    }

    /** Accusé complet, segments séparés par CR (HL7 v2). */
    public static String accuse(EnteteRecu recu, IssueReception issue, Emission emission) {
        String version = recu.version().isEmpty() ? VERSION_PAR_DEFAUT : recu.version();
        String msh = String.join("|", "MSH", "^~\\&", recu.destinataire(), recu.etablissementDestinataire(), recu.application(),
                recu.etablissement(), HORODATAGE.format(emission.moment()), "", "ACK^" + recu.evenement() + "^ACK", neutre(emission.controle()),
                recu.traitement().isEmpty() ? TRAITEMENT_PAR_DEFAUT : recu.traitement(), version);
        String msa = String.join("|", "MSA", issue.code().name(), recu.controle(), issue.motif().map(AccuseHl7::neutre).orElse(""));
        return issue.motif().filter(motif -> porteErr(version))
                .map(motif -> String.join("\r", msh, msa, "ERR|||" + ERREUR_APPLICATIVE + "^^HL70357^" + neutre(motif) + "^^99VMD|E"))
                .orElseGet(() -> String.join("\r", msh, msa));
    }

    /** ERR-3 (code d'erreur) et ERR-4 (gravité) n'existent qu'à partir de la version 2.5 (comparaison textuelle : aucun débordement). */
    static boolean porteErr(String version) {
        return version.matches("2\\.([5-9]|[1-9]\\d+)(\\..*)?");
    }

    /** Séparateurs HL7, retours de ligne et caractères de contrôle retirés, longueur bornée. */
    static String neutre(String valeur) {
        StringBuilder propre = new StringBuilder();
        valeur.chars().filter(caractere -> SEPARATEURS.indexOf(caractere) < 0 && !Character.isISOControl(caractere))
                .forEach(propre::appendCodePoint);
        return borne(propre.toString(), LONGUEUR_REPRISE);
    }

    private static String borne(String valeur, int longueur) {
        return valeur.length() > longueur ? valeur.substring(0, longueur) : valeur;
    }

    private static String champ(String[] champs, int indice) {
        return indice < champs.length ? champs[indice] : "";
    }

    private static String premiere(String champ, int composante) {
        String[] parties = champ.split("\\^", -1);
        return composante < parties.length ? parties[composante] : "";
    }
}

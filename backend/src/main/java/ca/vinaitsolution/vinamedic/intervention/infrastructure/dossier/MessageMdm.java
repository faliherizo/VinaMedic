package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier;

import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Message HL7 v2.5 d'un dépôt (VM-13c, ADR 0060) : MDM^T02 (original) ou MDM^T10 (remplacement d'une version déposée). PID-3 n° de
 * dossier (MR), PID-5 nom^prénom, PID-7 naissance ; PV1-19 n° d'admission ; TXA-2 code de type de document, TXA-12 identifiant unique
 * de la version (note-vN), TXA-13 version remplacée, TXA-17 {@code AU} (authentifié), TXA-22 signataire et instant ; OBX-2 {@code ED} :
 * PDF/A en base64. Le sexe, valeur du catalogue du tenant sans correspondance HL7 assurée, n'est pas transmis (il est imprimé).
 * Le texte libre est échappé (| ^ ~ \ &) ; segments séparés par CR.
 */
public final class MessageMdm {

    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter JOUR = DateTimeFormatter.BASIC_ISO_DATE;
    private static final int LONGUEUR_CONTROLE = 20;
    private static final int COMPOSANTE_INSTANT_PPN = 15;

    private MessageMdm() {
    }

    /** Identifiant du message (MSH-10, 20 caractères au plus en v2.5), stable pour un dépôt. */
    public static String controle(DocumentDeposeVue document) {
        return document.depot().toString().replace("-", "").substring(0, LONGUEUR_CONTROLE).toUpperCase(Locale.ROOT);
    }

    public static String composer(DocumentDeposeVue depose, Instant maintenant, ZoneId fuseau) {
        String evenement = depose.versions().remplacee().isPresent() ? "T10" : "T02";
        String horodatage = HORODATAGE.format(maintenant.atZone(fuseau));
        return String.join("\r",
                "MSH|^~\\&|VINAMEDIC|VINAMEDIC|DOSSIER|ETABLISSEMENT|" + horodatage + "||MDM^" + evenement + "^MDM_T02|" + controle(depose)
                        + "|P|2.5|||AL|NE||UNICODE UTF-8",
                "EVN|" + evenement + "|" + horodatage, pid(depose.document().usager()), pv1(depose.document().usager()),
                txa(depose, fuseau), obx(depose)) + "\r";
    }

    private static String pid(DocumentNoteVue.Usager usager) {
        return segment("PID", 7, champs -> {
            champs[1] = "1";
            champs[3] = echapper(usager.dossier().orElse("")) + "^^^^MR";
            champs[5] = echapper(usager.nom()) + "^" + echapper(usager.prenom());
            champs[7] = JOUR.format(usager.dateNaissance());
        });
    }

    private static String pv1(DocumentNoteVue.Usager usager) {
        return segment("PV1", 19, champs -> {
            champs[1] = "1";
            champs[2] = "U";
            champs[19] = echapper(usager.admission().orElse(""));
        });
    }

    /** Document : type, présentation, instants (signature), identifiants de version, statut authentifié, signataire (PPN-15 : instant). */
    private static String txa(DocumentDeposeVue depose, ZoneId fuseau) {
        DocumentNoteVue document = depose.document();
        String signature = document.signature().map(signee -> HORODATAGE.format(signee.le().atZone(fuseau))).orElse("");
        return segment("TXA", 22, champs -> {
            champs[1] = "1";
            champs[2] = echapper(document.typeDocument().code());
            champs[3] = "AP";
            champs[4] = signature;
            champs[6] = signature;
            champs[12] = identifiant(depose, depose.versions().deposee());
            champs[13] = depose.versions().remplacee().map(version -> identifiant(depose, version)).orElse("");
            champs[17] = "AU";
            champs[19] = "AV";
            champs[22] = document.signature().map(signee -> "^" + echapper(signee.signataire())
                    + "^".repeat(COMPOSANTE_INSTANT_PPN - 2) + signature).orElse("");
        });
    }

    private static String obx(DocumentDeposeVue depose) {
        return "OBX|1|ED|NOTE^" + echapper(depose.document().typeDocument().libelle()) + "^L||VINAMEDIC^AP^PDF^Base64^"
                + Base64.getEncoder().encodeToString(depose.pdf()) + "||||||F";
    }

    /** Accusé du moteur : AA ou CA acceptent (pour ce message), AE/AR/CE/CR refusent ; tout autre accusé est illisible. */
    public static EnvoiDossierUsager.Accuse lireAccuse(String reponse, String controle) {
        Optional<String[]> msa = Arrays.stream(reponse.split("[\r\n]+")).filter(segment -> segment.startsWith("MSA|")).findFirst()
                .map(segment -> segment.split("\\|", -1));
        if (msa.isEmpty() || msa.get().length < 3 || !controle.equals(msa.get()[2])) {
            return EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.ACCUSE_ILLISIBLE);
        }
        String code = msa.get()[1];
        if ("AA".equals(code) || "CA".equals(code)) {
            return EnvoiDossierUsager.Accuse.accepte(controle);
        }
        return EnvoiDossierUsager.Accuse.refuse(code.matches("[AC][ER]") ? "accuse-" + code : EnvoiDossierUsager.ACCUSE_ILLISIBLE);
    }

    /** Segment dont les champs 1 à {@code dernier} sont remplis par position (vides par défaut). */
    private static String segment(String nom, int dernier, Consumer<String[]> remplissage) {
        String[] champs = new String[dernier + 1];
        Arrays.fill(champs, "");
        champs[0] = nom;
        remplissage.accept(champs);
        return String.join("|", champs);
    }

    private static String identifiant(DocumentDeposeVue depose, int version) {
        return depose.note() + "-v" + version;
    }

    /** Échappement HL7 du texte libre ; l'échappement d'abord, pour ne pas doubler les autres. */
    static String echapper(String texte) {
        return texte.replace("\\", "\\E\\").replace("|", "\\F\\").replace("^", "\\S\\").replace("~", "\\R\\").replace("&", "\\T\\")
                .replace("\r", " ").replace("\n", " ");
    }
}

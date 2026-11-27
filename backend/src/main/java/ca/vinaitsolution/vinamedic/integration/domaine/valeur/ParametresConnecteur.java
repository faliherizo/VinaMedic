package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Configuration d'un connecteur, propre au tenant (ST-01) : système source (clé des correspondances, MT-04), installation
 * émettrice (MT-03), types d'identifiant du tenant (ST-13) portés par les identifiants HL7 « MR » (dossier) et « JHN »
 * (provincial). « MR » et « JHN » sont des codes du protocole HL7 (table 0203), pas des valeurs fonctionnelles.
 */
public record ParametresConnecteur(String systemeSource, UUID installation, String typeDossier, Optional<String> typeProvincial) {

    public static final String HL7_DOSSIER = "MR";
    public static final String HL7_PROVINCIAL = "JHN";
    static final String SYSTEME_INVALIDE = "integration.connecteur.systeme-invalide";
    static final String TYPE_INVALIDE = "integration.connecteur.type-invalide";
    private static final Pattern CODE = Pattern.compile("[A-Z0-9][A-Z0-9_-]{0,29}");

    public ParametresConnecteur {
        if (systemeSource == null || !CODE.matcher(systemeSource).matches()) {
            throw ValidationEchouee.surLeChamp("systemeSource", SYSTEME_INVALIDE);
        }
        Objects.requireNonNull(installation, "installation");
        if (typeDossier == null || !CODE.matcher(typeDossier).matches()) {
            throw ValidationEchouee.surLeChamp("typeDossier", TYPE_INVALIDE);
        }
        if (typeProvincial.filter(type -> !CODE.matcher(type).matches()).isPresent()) {
            throw ValidationEchouee.surLeChamp("typeProvincial", TYPE_INVALIDE);
        }
    }

    /** Type d'identifiant du tenant correspondant au code HL7 d'un identifiant reçu ; vide s'il n'est pas configuré. */
    public Optional<String> typeDe(String codeHl7) {
        if (HL7_DOSSIER.equals(codeHl7)) {
            return Optional.of(typeDossier);
        }
        return HL7_PROVINCIAL.equals(codeHl7) ? typeProvincial : Optional.empty();
    }
}

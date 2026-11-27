package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageLot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Découpe un lot de migration (ST-10, règle 2) : un message commence à chaque segment MSH ; les enveloppes FHS, BHS, BTS et FTS sont
 * ignorées ; des lignes avant le premier MSH forment un message que la réception rejettera comme illisible.
 */
public final class DecoupageLotHl7 {

    public static final int MAXIMUM = 5_000;
    static final String VIDE = "integration.lot.vide";
    static final String TROP_VOLUMINEUX = "integration.lot.trop-volumineux";
    static final String SANS_CONTROLE = "sans-controle";
    private static final Set<String> ENVELOPPES = Set.of("FHS", "BHS", "BTS", "FTS");
    private static final int INDICE_CONTROLE = 9;
    private static final int LONGUEUR_CONTROLE = 50;

    private DecoupageLotHl7() {
    }

    public static List<MessageLot> decouper(String contenu) {
        List<List<String>> messages = new ArrayList<>();
        Arrays.stream((contenu == null ? "" : contenu).split("[\\r\\n]+")).filter(ligne -> !ligne.isBlank())
                .filter(ligne -> !ENVELOPPES.contains(segment(ligne))).forEach(ligne -> {
                    if (messages.isEmpty() || "MSH".equals(segment(ligne))) {
                        messages.add(new ArrayList<>());
                    }
                    messages.getLast().add(ligne);
                });
        if (messages.isEmpty()) {
            throw ValidationEchouee.surLeChamp("contenu", VIDE);
        }
        if (messages.size() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("contenu", TROP_VOLUMINEUX);
        }
        return messages.stream().map(segments -> new MessageLot(String.join("\r", segments), controle(segments.getFirst()))).toList();
    }

    private static String segment(String ligne) {
        return ligne.length() < 3 ? ligne : ligne.substring(0, 3);
    }

    private static String controle(String premiere) {
        String[] champs = premiere.split("\\|", -1);
        String controle = "MSH".equals(segment(premiere)) && champs.length > INDICE_CONTROLE ? champs[INDICE_CONTROLE] : "";
        if (controle.isBlank()) {
            return SANS_CONTROLE;
        }
        return controle.length() <= LONGUEUR_CONTROLE ? controle : controle.substring(0, LONGUEUR_CONTROLE);
    }
}

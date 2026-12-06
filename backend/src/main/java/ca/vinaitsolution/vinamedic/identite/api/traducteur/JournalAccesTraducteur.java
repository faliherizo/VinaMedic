package ca.vinaitsolution.vinamedic.identite.api.traducteur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.identite.api.dto.JournalAccesDemande;
import ca.vinaitsolution.vinamedic.identite.application.critere.CriteresJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Filtres reçus → critères du journal des accès (VM-21) : nature de la liste fermée, période ordonnée, sujet borné. */
public final class JournalAccesTraducteur {

    public static final String NATURE_INCONNUE = "identite.journal-acces.nature-inconnue";
    public static final String PERIODE_INVALIDE = "identite.journal-acces.periode-invalide";
    public static final String SUJET_INVALIDE = "identite.journal-acces.sujet-invalide";
    static final int LONGUEUR_SUJET = 200;
    private static final Instant FIN_DES_TEMPS = Instant.parse("9999-12-31T00:00:00Z");

    private JournalAccesTraducteur() {
    }

    /** Jours inclusifs de la demande, lus dans le fuseau du service, en période semi-ouverte. */
    public static CriteresJournalAcces criteres(JournalAccesDemande demande, ZoneId fuseau) {
        if (demande.debut() != null && demande.fin() != null && demande.debut().isAfter(demande.fin())) {
            throw ValidationEchouee.surLeChamp("fin", PERIODE_INVALIDE);
        }
        return new CriteresJournalAcces(natures(Objects.requireNonNullElse(demande.nature(), List.of())), sujet(demande.sujet()),
                periode(demande.debut(), demande.fin(), fuseau));
    }

    private static Optional<CriteresJournalAcces.Periode> periode(LocalDate debut, LocalDate fin, ZoneId fuseau) {
        if (debut == null && fin == null) {
            return Optional.empty();
        }
        return Optional.of(new CriteresJournalAcces.Periode(debut == null ? Instant.EPOCH : debut.atStartOfDay(fuseau).toInstant(),
                fin == null ? FIN_DES_TEMPS : fin.plusDays(1).atStartOfDay(fuseau).toInstant()));
    }

    private static Set<EvenementAcces.Nature> natures(List<String> codes) {
        return codes.stream().map(code -> Arrays.stream(EvenementAcces.Nature.values()).filter(nature -> nature.name().equals(code))
                .findFirst().orElseThrow(() -> ValidationEchouee.surLeChamp("nature", NATURE_INCONNUE))).collect(Collectors.toSet());
    }

    private static Optional<String> sujet(String sujet) {
        Optional<String> nettoye = Optional.ofNullable(sujet).map(String::strip).filter(valeur -> !valeur.isEmpty());
        if (nettoye.filter(valeur -> valeur.length() > LONGUEUR_SUJET).isPresent()) {
            throw ValidationEchouee.surLeChamp("sujet", SUJET_INVALIDE);
        }
        return nettoye;
    }
}

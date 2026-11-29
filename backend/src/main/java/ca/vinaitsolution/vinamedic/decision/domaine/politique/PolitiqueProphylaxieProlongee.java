package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.service.DosesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Jugement;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Durée de l'antibioprophylaxie (EF-28 : ≤ 24 h, seuil du tenant) : aucune dose ciblée n'est administrée plus de
 * {@code dureeMaxHeures} heures après la fin de la chirurgie. Le motif nomme la dernière dose et sa distance à la fin. Sans aucune
 * dose, la durée est sans objet.
 */
public final class PolitiqueProphylaxieProlongee extends PolitiqueProphylaxie {

    public static final String DUREE_MAX = "dureeMaxHeures";
    public static final String MOTIF = "decision.motif.prophylaxie-prolongee";
    public static final String HEURES = "heures";

    @Override
    public TypeCritere type() {
        return TypeCritere.PROPHYLAXIE_PROLONGEE;
    }

    @Override
    protected List<DefinitionParametre> parametresDuCritere() {
        return List.of(DefinitionParametre.entier(DUREE_MAX, true, 1, 168));
    }

    @Override
    protected Jugement jugerDoses(ActeChirurgical acte, DosesProphylaxie.Doses doses, Parametres parametres,
                                  LocalDate jour) {
        int seuil = parametres.entier(DUREE_MAX);
        LocalDateTime limite = acte.finLe().plusHours(seuil);
        List<Prise> auDela = doses.postoperatoires().stream().filter(prise -> prise.administreeLe().isAfter(limite)).toList();
        if (!auDela.isEmpty()) {
            Prise derniere = auDela.getLast();
            long heures = Duration.between(acte.finLe(), derniere.administreeLe()).toHours();
            return Jugement.nonConforme(motif(MOTIF, acte, Map.of(MOLECULE, derniere.molecule(), HEURES, String.valueOf(heures),
                    SEUIL, String.valueOf(seuil))));
        }
        boolean sansDose = doses.induction().isEmpty() && doses.postoperatoires().isEmpty();
        return sansDose ? Jugement.SANS_OBJET : Jugement.CONFORME;
    }
}

package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/**
 * Contexte de prescription transmis avec la dose, s'il l'est : fréquence (code de la source), ordonnance chez la source et médecin
 * prescripteur (VM-18).
 */
public record Prescription(Optional<String> frequence, Optional<String> ordonnance, Optional<Prescripteur> prescripteur) {

    public static final Prescription AUCUNE = new Prescription(Optional.empty(), Optional.empty(), Optional.empty());
    public static final String INVALIDE = "pharmacie.administration.prescription-invalide";
    static final int FREQUENCE = 20;
    static final int ORDONNANCE = 60;

    public Prescription {
        Objects.requireNonNull(frequence, "frequence");
        Objects.requireNonNull(ordonnance, "ordonnance");
        Objects.requireNonNull(prescripteur, "prescripteur");
        if (frequence.filter(texte -> !OrigineAdministration.estTexteSource(texte, FREQUENCE)).isPresent()) {
            throw ValidationEchouee.surLeChamp("frequence", INVALIDE);
        }
        if (ordonnance.filter(texte -> !OrigineAdministration.estTexteSource(texte, ORDONNANCE)).isPresent()) {
            throw ValidationEchouee.surLeChamp("ordonnance", INVALIDE);
        }
    }
}

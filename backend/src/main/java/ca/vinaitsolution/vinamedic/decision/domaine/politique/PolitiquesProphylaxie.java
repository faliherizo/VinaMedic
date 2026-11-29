package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Registre des stratégies d'antibioprophylaxie (VM-11), sous-ensemble du registre du dépistage : la conformité d'une période n'en
 * lit que les règles dont la stratégie est enregistrée ici. Une stratégie s'y ajoute par sa classe et son enregistrement (OCP).
 */
public final class PolitiquesProphylaxie {

    private final Map<TypeCritere, PolitiqueProphylaxie> parType = new EnumMap<>(TypeCritere.class);

    public PolitiquesProphylaxie(List<PolitiqueProphylaxie> politiques) {
        politiques.forEach(politique -> {
            if (parType.putIfAbsent(politique.type(), politique) != null) {
                throw new IllegalArgumentException("Stratégie enregistrée deux fois : " + politique.type());
            }
        });
    }

    /** Les stratégies d'antibioprophylaxie livrées (VM-11) : choix, moment, durée. */
    public static PolitiquesProphylaxie livrees() {
        return new PolitiquesProphylaxie(List.of(new PolitiqueProphylaxieChoix(), new PolitiqueProphylaxieMoment(),
                new PolitiqueProphylaxieProlongee()));
    }

    /** Les stratégies d'antibioprophylaxie du registre du dépistage : une seule source pour le dépistage et la conformité. */
    public static PolitiquesProphylaxie parmi(PolitiquesDepistage depistage) {
        return new PolitiquesProphylaxie(depistage.toutes().stream().filter(PolitiqueProphylaxie.class::isInstance)
                .map(PolitiqueProphylaxie.class::cast).toList());
    }

    /** Stratégies enregistrées, dans l'ordre de leur type. */
    public List<PolitiqueProphylaxie> toutes() {
        return List.copyOf(parType.values());
    }

    /** La stratégie d'antibioprophylaxie de ce type, ou rien si ce type n'en est pas une. */
    public Optional<PolitiqueProphylaxie> politique(TypeCritere type) {
        return Optional.ofNullable(parType.get(type));
    }
}

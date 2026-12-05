package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Registre des stratégies livrées (OCP : une stratégie s'ajoute par une classe et son enregistrement, sans toucher aux autres).
 * Il valide les paramètres d'une version de règle selon sa stratégie : chaque erreur nomme son paramètre ({@code parametres.<nom>}).
 */
public final class PolitiquesDepistage {

    public static final String STRATEGIE_NON_LIVREE = "decision.regle.strategie-inconnue";

    private final Map<TypeCritere, PolitiqueDepistage> parType = new EnumMap<>(TypeCritere.class);

    public PolitiquesDepistage(List<PolitiqueDepistage> politiques) {
        politiques.forEach(politique -> {
            if (parType.putIfAbsent(politique.type(), politique) != null) {
                throw new IllegalArgumentException("Stratégie enregistrée deux fois : " + politique.type());
            }
        });
    }

    /** Les stratégies livrées avec le produit : dépistage (VM-10, ajustement rénal VM-17) et antibioprophylaxie chirurgicale (VM-11). */
    public static PolitiquesDepistage livrees() {
        return new PolitiquesDepistage(Stream.<PolitiqueDepistage>concat(Stream.of(new PolitiqueDureeDepassee(), new PolitiqueDesescalade(),
                        new PolitiquePassageIvPo(), new PolitiqueMoleculeSurveillee(), new PolitiquePrescriptionHorsParametres(),
                        new PolitiqueAjustementRenal()),
                PolitiquesProphylaxie.livrees().toutes().stream()).toList());
    }

    /** Stratégies enregistrées, dans l'ordre de leur type. */
    public List<PolitiqueDepistage> toutes() {
        return List.copyOf(parType.values());
    }

    /** @throws ValidationEchouee sur {@code strategie} si aucune stratégie de ce type n'est enregistrée */
    public PolitiqueDepistage politique(TypeCritere type) {
        PolitiqueDepistage politique = parType.get(type);
        if (politique == null) {
            throw ValidationEchouee.surLeChamp("strategie", STRATEGIE_NON_LIVREE);
        }
        return politique;
    }

    /** Cible commune puis paramètres propres de la stratégie. */
    public List<DefinitionParametre> parametres(TypeCritere type) {
        return Stream.concat(Cible.DEFINITIONS.stream(), politique(type).parametresPropres().stream()).toList();
    }

    /** @throws ValidationEchouee portant toutes les erreurs : paramètre inconnu, absent, mal formé, hors bornes, incohérent */
    public void valider(TypeCritere type, Parametres parametres) {
        List<DefinitionParametre> definitions = parametres(type);
        Set<String> connus = definitions.stream().map(DefinitionParametre::nom).collect(Collectors.toSet());
        List<ErreurChamp> erreurs = new ArrayList<>();
        parametres.valeurs().keySet().stream().filter(nom -> !connus.contains(nom)).sorted()
                .forEach(nom -> erreurs.add(new ErreurChamp("parametres." + nom, Parametres.NOM_INVALIDE)));
        definitions.forEach(definition -> definition.verifier(parametres.valeur(definition.nom())).ifPresent(erreurs::add));
        if (erreurs.isEmpty()) {
            erreurs.addAll(politique(type).verifierEnsemble(parametres));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }
}

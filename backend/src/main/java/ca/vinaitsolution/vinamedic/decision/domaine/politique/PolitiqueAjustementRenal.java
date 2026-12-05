package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Ajustement rénal à revoir (VM-17, EF-10) : une molécule visée est administrée (prise d'hier ou d'aujourd'hui) alors que la mesure
 * la plus récente de l'analyse désignée par la règle (code du catalogue des analyses suivies, typiquement la créatinine), prélevée
 * au plus {@code fenetreJours} jours avant le jour évalué, atteint le seuil. Seuil, analyse, molécules et fenêtre sont des données de
 * la règle ; une mesure plus ancienne, une analyse absente ou aucune prise courante ne produisent rien. Le motif nomme la molécule,
 * la valeur, son unité, le seuil et le jour du prélèvement.
 */
public final class PolitiqueAjustementRenal implements PolitiqueDepistage {

    public static final String ANALYSE = "analyse";
    public static final String SEUIL = "seuil";
    public static final String FENETRE = "fenetreJours";
    public static final String MOTIF = "decision.motif.ajustement-renal";

    @Override
    public TypeCritere type() {
        return TypeCritere.AJUSTEMENT_RENAL;
    }

    @Override
    public List<DefinitionParametre> parametresPropres() {
        return List.of(DefinitionParametre.code(ANALYSE, true), DefinitionParametre.decimal(SEUIL, true),
                DefinitionParametre.entier(FENETRE, true, 1, 30));
    }

    @Override
    public Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres) {
        Optional<String> molecule = contexte.prisesVisees(Cible.de(parametres)).stream().filter(contexte::estCourante)
                .map(Prise::molecule).sorted().findFirst();
        BigDecimal seuil = parametres.decimal(SEUIL).orElseThrow();
        String analyse = parametres.valeur(ANALYSE).orElseThrow();
        return molecule.flatMap(code -> derniere(contexte, analyse, parametres.entier(FENETRE))
                .filter(mesure -> mesure.valeur().compareTo(seuil) >= 0)
                .map(mesure -> new Motif(MOTIF, Map.of("molecule", code, "valeur", mesure.valeur().toPlainString(),
                        "unite", mesure.unite(), "seuil", seuil.toPlainString(), "preleveLe", mesure.preleveLe().toLocalDate().toString()))));
    }

    private static Optional<MesureSuivie> derniere(ContexteUsager contexte, String analyse, int fenetreJours) {
        return contexte.mesures().stream().filter(mesure -> mesure.analyse().equals(analyse))
                .filter(mesure -> !mesure.preleveLe().toLocalDate().isBefore(contexte.jour().minusDays(fenetreJours)))
                .filter(mesure -> !mesure.preleveLe().toLocalDate().isAfter(contexte.jour()))
                .max(Comparator.comparing(MesureSuivie::preleveLe));
    }
}

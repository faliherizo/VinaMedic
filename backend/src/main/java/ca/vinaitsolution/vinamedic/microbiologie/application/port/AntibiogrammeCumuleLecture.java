package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresPerimetreCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.CompteurCumulVue;

import java.util.List;

/**
 * Lecture de l'antibiogramme cumulé (CQRS, ADR 0003 ; calcul à la lecture, ADR 0046), sans agrégat : compteurs S/I/R des premiers
 * isolats du périmètre (règles R-1 à R-5 de VM-14) par organisme × antimicrobien, sans ordre garanti (l'appelant trie). Une
 * molécule non testée sur un organisme n'a pas de compteur.
 */
public interface AntibiogrammeCumuleLecture {

    /** Borné par les couples organisme × molécule des référentiels du tenant. */
    @ReferentielBorne
    List<CompteurCumulVue> compter(LocataireId locataire, CriteresPerimetreCumul perimetre);
}

package ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.RepriseLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerReprisesRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;

/**
 * Journal des reprises d'un antimicrobien, paginé (VM-01-R, CA-4) ; chaque auteur est nommé par son nom affiché, jamais par son
 * sujet. Antimicrobien absent ou d'un autre tenant : 404.
 */
public class ListerReprisesGestionnaire {

    private final RepriseLecture lecture;
    private final AnnuaireAuteurs annuaire;

    public ListerReprisesGestionnaire(RepriseLecture lecture, AnnuaireAuteurs annuaire) {
        this.lecture = lecture;
        this.annuaire = annuaire;
    }

    public Page<RepriseVue> traiter(ListerReprisesRequete requete) {
        Page<RepriseVue> page = lecture.lister(requete.locataire(), requete.id(), requete.pagination())
                .orElseThrow(AntimicrobienIntrouvable::new);
        return new Page<>(page.elements().stream().map(reprise -> reprise.nommee(reprise.trace().auteur()
                .flatMap(sujet -> annuaire.nomAffiche(requete.locataire(), new Acteur(sujet))))).toList(), page.page(),
                page.taille(), page.total());
    }
}

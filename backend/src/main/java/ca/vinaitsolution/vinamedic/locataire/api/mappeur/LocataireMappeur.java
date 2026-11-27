package ca.vinaitsolution.vinamedic.locataire.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.locataire.api.dto.LocataireReponse;
import ca.vinaitsolution.vinamedic.locataire.api.dto.NouveauLocataireDemande;
import ca.vinaitsolution.vinamedic.locataire.application.commande.InscrireLocataireCommande;
import ca.vinaitsolution.vinamedic.locataire.application.vue.LocataireVue;

/** Demandes ⇄ commandes et vues → réponses de la console plateforme. */
public final class LocataireMappeur {

    static final String ACTIF = "ACTIF";
    static final String SUSPENDU = "SUSPENDU";

    private LocataireMappeur() {
    }

    public static InscrireLocataireCommande commande(NouveauLocataireDemande demande) {
        return new InscrireLocataireCommande(demande.code(), demande.nom(), demande.languesActives(), demande.fuseauHoraire(),
                demande.administrateurInitial());
    }

    public static LocataireReponse reponse(LocataireVue vue) {
        return new LocataireReponse(vue.id(), vue.code(), vue.nom(), vue.languesActives(), vue.fuseauHoraire(),
                vue.administrateurInitial(), vue.estActif() ? ACTIF : SUSPENDU, vue.motifSuspension().orElse(null));
    }

    public static PageReponse<LocataireReponse> page(Page<LocataireVue> page) {
        return new PageReponse<>(page.elements().stream().map(LocataireMappeur::reponse).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }
}

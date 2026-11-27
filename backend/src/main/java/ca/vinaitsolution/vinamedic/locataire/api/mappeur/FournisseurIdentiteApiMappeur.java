package ca.vinaitsolution.vinamedic.locataire.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinamedic.locataire.api.dto.FournisseurIdentiteDemande;
import ca.vinaitsolution.vinamedic.locataire.api.dto.FournisseurIdentiteReponse;
import ca.vinaitsolution.vinamedic.locataire.api.dto.OrganisationConnexionReponse;
import ca.vinaitsolution.vinamedic.locataire.application.commande.DefinirFournisseurIdentiteCommande;
import ca.vinaitsolution.vinamedic.locataire.application.vue.OrganisationVue;
import ca.vinaitsolution.vinamedic.locataire.application.vue.ReglageFournisseurVue;

public final class FournisseurIdentiteApiMappeur {

    private FournisseurIdentiteApiMappeur() {
    }

    public static DefinirFournisseurIdentiteCommande.Saisie saisie(FournisseurIdentiteDemande demande) {
        return new DefinirFournisseurIdentiteCommande.Saisie(demande.emetteur(), demande.adresseCles(), demande.clientId(),
                demande.audience(), demande.etendue(), demande.revendicationSujet(), demande.estActif(),
                Boolean.TRUE.equals(demande.estVisibleAuChoix()));
    }

    public static FournisseurIdentiteReponse.Reglage reglage(ReglageFournisseurVue vue) {
        FournisseurIdentiteVue fournisseur = vue.fournisseur();
        return new FournisseurIdentiteReponse.Reglage(fournisseur.emetteur(), fournisseur.adresseCles(), fournisseur.clientId(),
                fournisseur.audience(), fournisseur.etendue(), fournisseur.revendicationSujet(), vue.estActif(),
                vue.estVisibleAuChoix());
    }

    public static OrganisationConnexionReponse organisation(OrganisationVue vue) {
        return new OrganisationConnexionReponse(vue.code(), vue.nom(), vue.emetteur(), vue.clientId(), vue.etendue());
    }
}

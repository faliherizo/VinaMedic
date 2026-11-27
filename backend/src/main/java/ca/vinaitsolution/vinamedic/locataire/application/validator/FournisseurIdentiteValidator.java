package ca.vinaitsolution.vinamedic.locataire.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.application.commande.DefinirFournisseurIdentiteCommande;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinamedic.locataire.domaine.politique.PolitiqueAdresseFournisseur;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.AdressesFournisseur;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.ClientOidc;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.RevendicationSujet;

import java.util.Optional;

/** Valide un fournisseur saisi : toutes les erreurs rapportées ensemble, chacune sur son champ. */
public class FournisseurIdentiteValidator {

    private final PolitiqueAdresseFournisseur politique;

    public FournisseurIdentiteValidator(PolitiqueAdresseFournisseur politique) {
        this.politique = politique;
    }

    public FournisseurIdentite valider(LocataireId locataire, DefinirFournisseurIdentiteCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<String> emetteur = erreurs.champ(() -> politique.verifier("emetteur", saisie.emetteur()));
        Optional<String> cles = erreurs.champ(() -> politique.verifier("adresseCles", saisie.adresseCles()));
        Optional<ClientOidc> client = erreurs.champ(() -> new ClientOidc(saisie.clientId(), saisie.audience(), saisie.etendue()));
        Optional<RevendicationSujet> sujet = erreurs.champ(() -> new RevendicationSujet(saisie.revendicationSujet()));
        erreurs.verifier();
        return new FournisseurIdentite(locataire, new AdressesFournisseur(emetteur.orElseThrow(), cles.orElseThrow()),
                client.orElseThrow(), new FournisseurIdentite.Reglage(sujet.orElseThrow(), saisie.estActif(),
                saisie.estVisibleAuChoix()));
    }
}

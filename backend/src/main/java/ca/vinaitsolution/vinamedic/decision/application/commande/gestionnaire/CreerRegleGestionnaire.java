package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.decision.application.commande.CreerRegleCommande;
import ca.vinaitsolution.vinamedic.decision.application.validator.ContenuRegleValidator;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ReglesTropNombreuses;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CodeRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;

import java.util.Optional;

/**
 * Crée une règle de dépistage et son premier brouillon (EF-23) ; l'unicité du code est garantie par la base (409). Le brouillon
 * n'alerte qu'une fois approuvé par une autre personne, à sa date d'effet.
 */
public class CreerRegleGestionnaire {

    private final RegleRepository regles;
    private final ContenuRegleValidator validateur;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public CreerRegleGestionnaire(RegleRepository regles, ContenuRegleValidator validateur, GenerateurIdentifiant generateur,
                                  Horloge horloge) {
        this.regles = regles;
        this.validateur = validateur;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "decision.regle.creer")
    public RegleId traiter(CreerRegleCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeRegle> code = erreurs.champ(() -> new CodeRegle(commande.code()));
        Optional<TexteBilingue> libelles = erreurs.champ(() -> TexteBilingue.lire("libelles", RegleDepistage.LIBELLE_MAXIMAL,
                commande.libelles()));
        ContenuRegle contenu = validateur.valider(commande.locataire(), commande.contenu(), erreurs);
        if (regles.nombre(commande.locataire()) >= RegleRepository.REGLES_MAXIMUM) {
            throw new ReglesTropNombreuses();
        }
        RegleDepistage regle = RegleDepistage.nouvelle(new RegleDepistage.Identite(new RegleId(generateur.nouveau()),
                commande.locataire(), code.orElseThrow()), libelles.orElseThrow(), new RegleDepistage.PremierBrouillon(contenu,
                new Signature(commande.auteur(), horloge.maintenant()), horloge.aujourdhui()));
        regles.ajouter(regle);
        return regle.id();
    }
}

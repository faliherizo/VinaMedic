package ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.application.commande.CreerModeleRapportCommande;
import ca.vinaitsolution.vinamedic.rapport.application.service.RegistreSources;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CodeModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.LibellesRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;

import java.util.Optional;

/** Crée un modèle de rapport (EF-05) : code unique, au plus 200 par tenant, critères admis par la source du type. */
public class CreerModeleRapportGestionnaire {

    /** Modèle créé et sa version (ETag). */
    public record Cree(ModeleRapportId id, VersionAgregat version) {
    }

    /** Registre des sources, identifiants et horloge. */
    public record Services(RegistreSources sources, GenerateurIdentifiant identifiants, Horloge horloge) {
    }

    private final ModeleRapportRepository modeles;
    private final Services services;

    public CreerModeleRapportGestionnaire(ModeleRapportRepository modeles, Services services) {
        this.modeles = modeles;
        this.services = services;
    }

    public Cree traiter(CreerModeleRapportCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeModeleRapport> code = erreurs.champ(() -> new CodeModeleRapport(commande.code()));
        Optional<LibellesRapport> libelles = erreurs.champ(() -> new LibellesRapport(commande.libelles()));
        Optional<SaisieRapportValidator.Validee> saisie = erreurs.champ(() -> SaisieRapportValidator.valider(commande.saisie()));
        erreurs.verifier();
        services.sources().pour(saisie.orElseThrow().criteres());
        ModeleRapport modele = ModeleRapport.creer(new ModeleRapport.Identite(new ModeleRapportId(services.identifiants().nouveau()),
                commande.locataire(), code.orElseThrow()), new ModeleRapport.Definition(libelles.orElseThrow(), saisie.orElseThrow().criteres(),
                saisie.orElseThrow().periode()), commande.auteur(), services.horloge().maintenant());
        modeles.ajouter(modele);
        return new Cree(modele.identite().id(), modele.revision().version());
    }
}

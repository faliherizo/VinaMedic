package ca.vinaitsolution.vinamedic.locataire.domaine.port;

import ca.vinaitsolution.vinamedic.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.TaxeId;

import java.util.Optional;

/** Taxes de la plateforme (ADR 0021) : données de l'éditeur, désignées par un identifiant de l'éditeur (ADR 0020). */
public interface TaxeRepository {

    /** @throws ca.vinaitsolution.vinamedic.locataire.domaine.exception.CodeTaxeDejaUtilise si le code existe déjà */
    void ajouter(Taxe taxe);

    void mettreAJour(Taxe taxe);

    Optional<Taxe> charger(TaxeId id);
}

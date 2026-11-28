package ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionDejaDefinie;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;
import ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.depot.ConversionUniteDepot;
import ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.mappeur.ConversionPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. Ajout seul ; deux définitions concurrentes de la même paire
 * butent sur l'index unique non orienté, traduit en {@link ConversionDejaDefinie}.
 */
@Repository
public class ConversionUniteRepositoryAdaptateur implements ConversionUniteRepository {

    private final ConversionUniteDepot depot;
    private final PorteeLocataire portee;

    @PersistenceContext
    private EntityManager entites;

    public ConversionUniteRepositoryAdaptateur(ConversionUniteDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(ConversionUnite conversion) {
        portee.appliquer(conversion.locataire());
        try {
            entites.persist(ConversionPersistanceMappeur.ligne(conversion));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, ConversionDejaDefinie::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existe(LocataireId locataire, CodeUnite une, CodeUnite autre) {
        portee.appliquer(locataire);
        return depot.existsByLocataireIdAndUniteSourceAndUniteCible(locataire.valeur(), une.valeur(), autre.valeur())
                || depot.existsByLocataireIdAndUniteSourceAndUniteCible(locataire.valeur(), autre.valeur(), une.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public TableConversions table(LocataireId locataire) {
        portee.appliquer(locataire);
        return new TableConversions(depot.findByLocataireId(locataire.valeur()).stream()
                .map(ligne -> new TableConversions.Conversion(ligne.uniteSource(), ligne.uniteCible(), ligne.facteur()))
                .toList());
    }
}

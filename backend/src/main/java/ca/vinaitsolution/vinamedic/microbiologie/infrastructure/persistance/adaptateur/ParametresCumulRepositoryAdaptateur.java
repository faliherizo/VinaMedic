package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot.ParametresCumulDepot;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.ParametresCumulJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant, en ajout seul : chaque définition insère la version que porte
 * sa révision ({@code versionLue + 1}). Une version lue dépassée devient {@code ModificationConcurrente} nommant l'auteur et
 * l'instant de la version courante (ADR 0040) ; une version prise entre-temps par une écriture concurrente (clé primaire), un
 * refus sans auteur.
 */
@Repository
public class ParametresCumulRepositoryAdaptateur implements ParametresCumulRepository {

    private final ParametresCumulDepot depot;
    private final PorteeLocataire portee;

    @PersistenceContext
    private EntityManager entites;

    public ParametresCumulRepositoryAdaptateur(ParametresCumulDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresCumul charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return courante(locataire).map(ligne -> new ParametresCumul(locataire, new ParametresCumul.Definition(
                        new SeuilIsolats(ligne.seuilMinimal()), Set.copyOf(ligne.specimensDepistage())),
                new Revision(new VersionAgregat(ligne.numero()), Optional.of(new Acteur(ligne.auteur())), ligne.enregistreLe())))
                .orElseGet(() -> ParametresCumul.initiaux(locataire));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresCumul parametres, VersionAgregat versionLue) {
        LocataireId locataire = parametres.locataire();
        ParametresCumul courants = charger(locataire);
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        // La version relue est détachée : c'est la clé primaire, en base, qui tranche une écriture concurrente.
        entites.clear();
        Revision revision = parametres.revision();
        try {
            entites.persist(new ParametresCumulJpa(new ParametresCumulJpa.Ligne(locataire.valeur(), revision.version().numero(),
                    parametres.definition().seuil().valeur(), List.copyOf(parametres.definition().specimensDepistage()),
                    revision.auteur().map(Acteur::sujet).orElseThrow(), revision.le())));
            entites.flush();
        } catch (RuntimeException erreur) {
            // La transaction est perdue après l'échec : aucune relecture possible, l'auteur concurrent reste inconnu.
            throw ViolationUnicite.traduire(erreur, () -> new ModificationConcurrente(Optional.empty(), revision.le()));
        }
    }

    private Optional<ParametresCumulJpa.Ligne> courante(LocataireId locataire) {
        return depot.findFirstByLocataireIdOrderByNumeroDesc(locataire.valeur()).map(ParametresCumulJpa::ligne);
    }
}

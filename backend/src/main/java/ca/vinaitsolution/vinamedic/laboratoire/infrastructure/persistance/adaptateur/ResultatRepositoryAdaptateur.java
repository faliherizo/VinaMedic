package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.depot.ResultatDepot;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa.ResultatJpa;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.mappeur.LaboratoirePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. */
@Repository
public class ResultatRepositoryAdaptateur implements ResultatRepository {

    private final ResultatDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ResultatRepositoryAdaptateur(ResultatDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Resultat resultat) {
        portee.appliquer(resultat.locataire());
        try {
            entites.persist(new ResultatJpa(resultat));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, ReceptionConcurrente::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Resultat resultat) {
        portee.appliquer(resultat.locataire());
        entites.merge(new ResultatJpa(resultat));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Resultat> parOrigine(LocataireId locataire, OrigineResultat origine) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndSystemeSourceAndIdentifiantSource(locataire.valeur(), origine.systemeSource(),
                origine.identifiant()).map(LaboratoirePersistanceMappeur::resultat);
    }
}

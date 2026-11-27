package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.AntimicrobienDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AntimicrobienJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmaciePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. */
@Repository
public class AntimicrobienRepositoryAdaptateur implements AntimicrobienRepository {

    private final AntimicrobienDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AntimicrobienRepositoryAdaptateur(AntimicrobienDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Antimicrobien antimicrobien) {
        portee.appliquer(antimicrobien.locataire());
        try {
            entites.persist(new AntimicrobienJpa(antimicrobien));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CodeAntimicrobienDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Antimicrobien antimicrobien) {
        portee.appliquer(antimicrobien.locataire());
        entites.merge(new AntimicrobienJpa(antimicrobien));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Antimicrobien> parId(LocataireId locataire, AntimicrobienId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(PharmaciePersistanceMappeur::antimicrobien);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Antimicrobien> parCode(LocataireId locataire, CodeAntimicrobien code) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndCode(locataire.valeur(), code.valeur()).map(PharmaciePersistanceMappeur::antimicrobien);
    }
}

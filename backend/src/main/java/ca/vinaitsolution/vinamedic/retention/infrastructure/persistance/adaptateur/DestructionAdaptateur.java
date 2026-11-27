package ca.vinaitsolution.vinamedic.retention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.retention.application.port.Destruction;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Destruction par la seule fonction {@code retention.purger} (ADR 0015) : le rôle applicatif n'a aucun DELETE. */
@Repository
public class DestructionAdaptateur implements Destruction {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public DestructionAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public int detruire(LocataireId locataire, String categorie, Instant avant, int limite) {
        portee.appliquer(locataire);
        Object detruites = entites.createNativeQuery("SELECT retention.purger(:categorie, :locataire, :avant, :limite)")
                .setParameter("categorie", categorie).setParameter("locataire", locataire.valeur())
                .setParameter("avant", OffsetDateTime.ofInstant(avant, ZoneOffset.UTC)).setParameter("limite", limite).getSingleResult();
        return ((Number) detruites).intValue();
    }
}

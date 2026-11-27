package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresenceSejours;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.depot.SejourDepot;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

/** Patients-jours calculés en base (agrégat borné, aucun séjour chargé en mémoire). */
@Repository
public class PresenceSejoursAdaptateur implements PresenceSejours {

    private final SejourDepot depot;
    private final PorteeLocataire portee;

    public PresenceSejoursAdaptateur(SejourDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public long patientsJours(LocataireId locataire, String installationId, LocalDate debut, LocalDate fin) {
        portee.appliquer(locataire);
        return depot.patientsJours(locataire.valeur(), UUID.fromString(installationId), debut, fin.plusDays(1));
    }
}

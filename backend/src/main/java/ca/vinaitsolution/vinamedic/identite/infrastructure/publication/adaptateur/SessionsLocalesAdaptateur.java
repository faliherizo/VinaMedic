package ca.vinaitsolution.vinamedic.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.CompteLocalDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Génération en vigueur du compte local d'un sujet, lue à chaque requête d'une session locale (ADR 0039), dans la portée du tenant. */
@Component
public class SessionsLocalesAdaptateur implements SessionsLocales {

    private final CompteLocalDepot comptes;
    private final PorteeLocataire portee;

    public SessionsLocalesAdaptateur(CompteLocalDepot comptes, PorteeLocataire portee) {
        this.comptes = comptes;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estEnVigueur(LocataireId locataire, String sujet, int generation) {
        portee.appliquer(locataire);
        return comptes.generationDuSujet(locataire.valeur(), sujet).filter(courante -> courante == generation).isPresent();
    }
}

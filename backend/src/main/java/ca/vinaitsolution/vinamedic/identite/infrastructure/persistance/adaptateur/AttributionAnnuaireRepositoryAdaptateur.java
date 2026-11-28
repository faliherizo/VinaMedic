package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.AttributionAnnuaireDepot;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Attributions de source {@code annuaire} (EF-31), remplacées à chaque connexion ; les attributions manuelles restent. */
@Repository
public class AttributionAnnuaireRepositoryAdaptateur implements AttributionAnnuaireRepository {

    private final AttributionAnnuaireDepot depot;
    private final GenerateurIdentifiant identifiants;
    private final PorteeLocataire portee;

    public AttributionAnnuaireRepositoryAdaptateur(AttributionAnnuaireDepot depot, GenerateurIdentifiant identifiants,
                                                   PorteeLocataire portee) {
        this.depot = depot;
        this.identifiants = identifiants;
        this.portee = portee;
    }

    @Override
    @Transactional
    public Set<RoleId> remplacer(LocataireId locataire, UtilisateurId utilisateur, Set<RoleId> roles) {
        portee.appliquer(locataire);
        Set<UUID> attendus = roles.stream().map(RoleId::valeur).collect(Collectors.toSet());
        Set<UUID> retires = depot.roles(locataire.valeur(), utilisateur.valeur()).stream().filter(role -> !attendus.contains(role))
                .collect(Collectors.toSet());
        retires.forEach(role -> depot.retirer(locataire.valeur(), utilisateur.valeur(), role));
        attendus.forEach(role -> depot.ajouter(locataire.valeur(), identifiants.nouveau(), utilisateur.valeur(), role));
        return retires.stream().map(RoleId::new).collect(Collectors.toUnmodifiableSet());
    }
}

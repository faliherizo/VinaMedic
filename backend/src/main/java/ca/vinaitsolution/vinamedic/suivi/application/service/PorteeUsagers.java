package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.application.port.ResolutionPermissions;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Portée d'installation sur un usager (MT-07, CLAUDE.md règle 8) : un usager est dans la portée si l'une des permissions de la route
 * vaut pour tout le tenant, ou si son <strong>dernier séjour</strong> (ADT) est dans une installation où elle vaut ; un usager sans
 * séjour n'est dans la portée que d'une permission valant pour tout le tenant (ADR 0053). La même règle s'applique à l'utilisateur de
 * la requête et au destinataire d'un suivi. Hors portée, inconnu ou d'un autre tenant : 404 indistinct.
 */
public record PorteeUsagers(RepertoirePatients patients, PorteeUtilisateur utilisateur, SejoursEnCours sejours,
                            ResolutionPermissions resolution) {

    public PorteeUsagers {
        Objects.requireNonNull(patients, "patients");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(sejours, "sejours");
        Objects.requireNonNull(resolution, "resolution");
    }

    /** @throws PatientInconnu si l'usager est inconnu du tenant ou hors de la portée de toutes ces permissions */
    public void exigerVisible(LocataireId locataire, UsagerRef usager, String... permissions) {
        if (!estVisible(locataire, usager, permissions)) {
            throw new PatientInconnu();
        }
    }

    /** L'usager est-il connu du tenant et dans la portée de l'utilisateur de la requête pour l'une de ces permissions ? */
    public boolean estVisible(LocataireId locataire, UsagerRef usager, String... permissions) {
        Set<UUID> union = new HashSet<>();
        for (String permission : List.of(permissions)) {
            Optional<Set<UUID>> autorisees = utilisateur.installationsAutorisees(permission);
            if (autorisees.isEmpty()) {
                return patients.existe(locataire, usager.valeur().toString());
            }
            union.addAll(autorisees.get());
        }
        return dansLesInstallations(locataire, usager, Optional.of(union));
    }

    /** L'usager est-il dans la portée de cette permission pour la personne de ce sujet (destinataire d'un suivi) ? */
    public boolean estVisiblePour(LocataireId locataire, UsagerRef usager, String sujet, String permission) {
        return dansLesInstallations(locataire, usager, resolution.permissions(locataire, sujet).installationsAutorisees(permission));
    }

    /** Vide : tout le tenant ; sinon le dernier séjour de l'usager doit être dans l'une de ces installations. */
    private boolean dansLesInstallations(LocataireId locataire, UsagerRef usager, Optional<Set<UUID>> autorisees) {
        String identifiant = usager.valeur().toString();
        if (!patients.existe(locataire, identifiant)) {
            return false;
        }
        return autorisees.isEmpty() || sejours.derniersDe(locataire, Set.of(identifiant)).stream().findFirst()
                .map(sejour -> autorisees.get().contains(sejour.installationId())).orElse(false);
    }
}

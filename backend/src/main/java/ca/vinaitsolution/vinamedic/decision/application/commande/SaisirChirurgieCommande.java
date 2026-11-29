package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Saisir le cas chirurgical d'un usager (EF-28) : type du catalogue du tenant, heures d'incision et de fin (heure locale de
 * l'établissement). Les champs absents sont rapportés par la validation (400 nommant le champ).
 */
public record SaisirChirurgieCommande(LocataireId locataire, UUID patientId, String typeChirurgie, LocalDateTime incisionLe,
                                      LocalDateTime finLe, Acteur auteur) {
}

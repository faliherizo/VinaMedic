package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.UUID;

/** Ajout d'un usager à une liste, ou première décision sur un membre de la portée : annotation (≤ 1 000), retrait. */
public record InscriptionUsagerListeDemande(UUID patientId, String annotation, Boolean estRetire) {

    @Override
    public String toString() {
        return "InscriptionUsagerListeDemande[patientId=" + patientId + ", annotation=***, estRetire=" + estRetire + "]";
    }
}

package ca.vinaitsolution.vinamedic.suivi.api.dto;

/** Annotation (vide : retirée) et retrait d'un usager de la liste, sur la version lue (If-Match). */
public record ModificationUsagerListeDemande(String annotation, Boolean estRetire) {

    @Override
    public String toString() {
        return "ModificationUsagerListeDemande[annotation=***, estRetire=" + estRetire + "]";
    }
}

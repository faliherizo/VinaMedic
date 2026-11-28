package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.List;

/** Isolat de l'antibiogramme rattaché à la culture : organisme, statut et numéro de la version courante, sensibilités. */
public record IsolatLigneTempsReponse(LibelleLigneTempsReponse organisme, String statut, int version,
                                      List<SensibiliteLigneTempsReponse> sensibilites) {
}

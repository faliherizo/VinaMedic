package ca.vinaitsolution.vinamedic.locataire.api.dto;

import java.util.List;

public record NouveauLocataireDemande(String code, String nom, List<String> languesActives, String fuseauHoraire,
                                      String administrateurInitial) {
}

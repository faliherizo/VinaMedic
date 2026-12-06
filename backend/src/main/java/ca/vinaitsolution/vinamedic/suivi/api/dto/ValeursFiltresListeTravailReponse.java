package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.List;

/** Valeurs proposées aux filtres d'une liste (VM-26) : médecins, motifs d'admission et spécialités de ses usagers, triés par code. */
public record ValeursFiltresListeTravailReponse(List<UsagerListeReponse.MedecinListeTravailReponse> medecins,
                                                List<OptionsListesTravailReponse.CodeListeTravailReponse> motifs,
                                                List<OptionsListesTravailReponse.CodeListeTravailReponse> specialites) {

    public ValeursFiltresListeTravailReponse {
        medecins = List.copyOf(medecins);
        motifs = List.copyOf(motifs);
        specialites = List.copyOf(specialites);
    }
}

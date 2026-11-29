package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.decision.application.mappeur.ChirurgiesMappeur;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireChirurgieRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;

import java.util.Optional;

/** Un cas chirurgical ; vide s'il n'existe pas ou appartient à un autre tenant (404 indistinct). */
public class LireChirurgieGestionnaire {

    private final ChirurgieLecture lecture;
    private final TypesChirurgie types;
    private final AnnuaireAuteurs annuaire;

    public LireChirurgieGestionnaire(ChirurgieLecture lecture, TypesChirurgie types, AnnuaireAuteurs annuaire) {
        this.lecture = lecture;
        this.types = types;
        this.annuaire = annuaire;
    }

    public Optional<ChirurgieVue> traiter(LireChirurgieRequete requete) {
        return lecture.lire(requete.locataire(), requete.id()).map(ChirurgiesMappeur.nommer(requete.locataire(), annuaire,
                ChirurgiesMappeur.libelles(types.types(requete.locataire()))));
    }
}

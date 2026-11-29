package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresChirurgies;
import ca.vinaitsolution.vinamedic.decision.application.mappeur.ChirurgiesMappeur;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerChirurgiesRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;

/** Cas chirurgicaux d'un usager ou d'une période (EF-28), incision la plus récente d'abord ; auteurs nommés, types libellés. */
public class ListerChirurgiesGestionnaire {

    public static final String PERIODE_INVALIDE = "decision.prophylaxie.periode-invalide";

    private final ChirurgieLecture lecture;
    private final TypesChirurgie types;
    private final AnnuaireAuteurs annuaire;

    public ListerChirurgiesGestionnaire(ChirurgieLecture lecture, TypesChirurgie types, AnnuaireAuteurs annuaire) {
        this.lecture = lecture;
        this.types = types;
        this.annuaire = annuaire;
    }

    /** @throws ValidationEchouee sur {@code au} si la période finit avant de commencer */
    public Page<ChirurgieVue> traiter(ListerChirurgiesRequete requete) {
        if (requete.du().isPresent() && requete.au().filter(au -> au.isBefore(requete.du().get())).isPresent()) {
            throw ValidationEchouee.surLeChamp("au", PERIODE_INVALIDE);
        }
        return lecture.lister(requete.locataire(), new CriteresChirurgies(requete.patient(), requete.du(), requete.au(),
                requete.pagination())).convertir(ChirurgiesMappeur.nommer(requete.locataire(), annuaire,
                ChirurgiesMappeur.libelles(types.types(requete.locataire()))));
    }
}

package ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ObservationRecue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Traduit les codes du système source en valeurs du tenant (ST-01 bis, règle 5) par les correspondances en vigueur, dans les
 * catalogues que le tenant a désignés ; un code sans correspondance n'a jamais de valeur par défaut.
 */
public class TraductionResultatGestionnaire {

    private final ParametresLaboratoireRepository parametres;
    private final ValeursCatalogue catalogues;

    public TraductionResultatGestionnaire(ParametresLaboratoireRepository parametres, ValeursCatalogue catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    public VersionResultat.Constats constats(LocataireId locataire, ResultatRecuVue recu) {
        ParametresLaboratoire courants = parametres.charger(locataire);
        Origine origine = new Origine(locataire, recu.systemeSource());
        ValeurRef specimen = origine.traduire(courants.exigerCatalogueSpecimens(), recu.codeSpecimen(),
                CorrespondanceAbsente::specimen);
        List<String> codesOrganismes = courants.organismesParmi(recu.observations().stream()
                .map(observation -> new ObservationRecue(observation.code(), observation.valeur())).toList());
        List<ValeurRef> organismes = codesOrganismes.stream()
                .map(code -> origine.traduire(courants.exigerCatalogueOrganismes(), code, CorrespondanceAbsente::organisme))
                .distinct().toList();
        return new VersionResultat.Constats(specimen, recu.preleveLe(), organismes);
    }

    /** Le tenant et le système source dont les codes sont traduits. */
    private final class Origine {

        private final LocataireId locataire;
        private final String systemeSource;

        private Origine(LocataireId locataire, String systemeSource) {
            this.locataire = locataire;
            this.systemeSource = systemeSource;
        }

        private ValeurRef traduire(CatalogueRef catalogue, String code, Supplier<CorrespondanceAbsente> absente) {
            Optional<ValeurRef> valeur = catalogues.resoudre(locataire, catalogue.valeur().toString(), systemeSource, code)
                    .map(vue -> new ValeurRef(vue.id()));
            return valeur.orElseThrow(absente);
        }
    }
}

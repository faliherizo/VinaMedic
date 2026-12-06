package ca.vinaitsolution.vinamedic.suivi.api.traducteur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.suivi.api.dto.NouvelleListeTravailDemande;
import ca.vinaitsolution.vinamedic.suivi.api.dto.UsagersListeTravailDemande;
import ca.vinaitsolution.vinamedic.suivi.application.critere.ChampTriListe;
import ca.vinaitsolution.vinamedic.suivi.application.critere.CriteresListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FiltresUsagersListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NaturePortee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Demandes HTTP des listes de travail → objets de l'application, validés à la frontière (400 nommant le champ). */
public final class ListesTravailTraducteur {

    static final String TRI_INVALIDE = "suivi.liste-travail.tri-invalide";
    static final String FORMAT_INVALIDE = "commun.validation.format-invalide";

    private ListesTravailTraducteur() {
    }

    /** @throws ValidationEchouee sur {@code nature}, {@code uniteId} ou {@code specialiteCode} */
    public static PorteeListe portee(NouvelleListeTravailDemande demande) {
        NaturePortee nature = Arrays.stream(NaturePortee.values()).filter(candidate -> candidate.name().equals(demande.nature()))
                .findFirst().orElseThrow(() -> ValidationEchouee.surLeChamp("nature", PorteeListe.INVALIDE));
        return new PorteeListe(nature, nature == NaturePortee.UNITE ? Optional.ofNullable(demande.uniteId()) : Optional.empty(),
                nature == NaturePortee.SPECIALITE ? Optional.ofNullable(demande.specialiteCode()) : Optional.empty());
    }

    /** @throws ValidationEchouee sur {@code tri}, {@code ordre}, {@code motif}, {@code medecin} ou {@code specialite} */
    public static CriteresListeTravail criteres(UsagersListeTravailDemande demande) {
        ChampTriListe tri = Optional.ofNullable(demande.tri()).filter(texte -> !texte.isBlank())
                .map(texte -> Arrays.stream(ChampTriListe.values()).filter(champ -> champ.name().equals(texte)).findFirst()
                        .orElseThrow(() -> ValidationEchouee.surLeChamp("tri", TRI_INVALIDE)))
                .orElse(ChampTriListe.PRIORITE);
        String ordre = Optional.ofNullable(demande.ordre()).filter(texte -> !texte.isBlank()).orElse("asc");
        if (!ordre.equals("asc") && !ordre.equals("desc")) {
            throw ValidationEchouee.surLeChamp("ordre", FORMAT_INVALIDE);
        }
        return new CriteresListeTravail(tri, ordre.equals("desc"), Boolean.TRUE.equals(demande.enAlerte()), FiltresUsagersListe.saisis(
                Set.copyOf(demande.medecin()), Set.copyOf(demande.motif()), Set.copyOf(demande.specialite())));
    }

    public static Pagination pagination(UsagersListeTravailDemande demande) {
        return pagination(demande.page(), demande.taille());
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static SaisieEntree saisie(String annotation, Boolean estRetire) {
        return new SaisieEntree(Boolean.TRUE.equals(estRetire), Annotation.saisie(Optional.ofNullable(annotation)));
    }
}

package ca.vinaitsolution.vinamedic.parcours.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.parcours.api.dto.SejourListeReponse;
import ca.vinaitsolution.vinamedic.parcours.application.critere.ChampTriSejour;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresSejours;
import ca.vinaitsolution.vinamedic.parcours.application.requete.ListerSejoursInstallationRequete;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.ListerSejoursInstallationGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Liste des séjours d'une installation (ST-16 a, règle 6) : {@code tri} parmi {@code admission}, {@code duree}, {@code specialite},
 * {@code medecin}, {@code age}, {@code raison}, précédé de « - » pour l'ordre décroissant ; filtres facultatifs, dont la raison
 * d'admission (code PV2-3, VM-19).
 */
@RestController
@RequestMapping("/api/v1/parcours/sejours")
public class SejoursInstallationController {

    static final String TRI_INVALIDE = "commun.pagination.tri-invalide";
    static final String RAISON_TROP_LONGUE = "parcours.sejour.raison-trop-longue";
    /** Longueur de la colonne {@code parcours.sejour.raison_code} (PV2-3) : un code plus long ne peut pas avoir été reçu. */
    static final int LONGUEUR_RAISON = 20;

    private final ContexteLocataire contexte;
    private final ListerSejoursInstallationGestionnaire liste;

    public SejoursInstallationController(ContexteLocataire contexte, ListerSejoursInstallationGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    /** Jours d'admission, bornes incluses, liés aux paramètres {@code debut} et {@code fin}. */
    public record Periode(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
    }

    /** Filtres de la liste, liés aux paramètres de même nom ; sexe et âge à l'admission (ST-20). */
    public record Filtres(String specialite, String medecin, Integer dureeMin, Integer dureeMax, String sexe, Integer ageMin, Integer ageMax,
                          String raison) {
    }

    /** Tri et page demandés, liés aux paramètres de même nom. */
    public record Affichage(String tri, Integer page, Integer taille) {

        public Affichage {
            page = page == null ? 1 : page;
            taille = taille == null ? Pagination.TAILLE_PAR_DEFAUT : taille;
        }
    }

    @GetMapping
    public PageReponse<SejourListeReponse> lister(@RequestParam UUID installationId, Periode periode, Filtres filtres, Affichage affichage) {
        Page<SejourListeVue> page = liste.traiter(new ListerSejoursInstallationRequete(contexte.locataireId(), installationId,
                new CriteresSejours.Periode(periode.debut(), periode.fin()), new CriteresSejours.Filtres(texte(filtres.specialite()), texte(filtres.medecin()),
                Optional.ofNullable(filtres.dureeMin()), Optional.ofNullable(filtres.dureeMax()), new CriteresSejours.Profil(texte(filtres.sexe()),
                Optional.ofNullable(filtres.ageMin()), Optional.ofNullable(filtres.ageMax())), raison(filtres.raison())),
                new ListerSejoursInstallationRequete.Affichage(tri(affichage.tri()), new Pagination(affichage.page(), affichage.taille()))));
        return new PageReponse<>(page.elements().stream().map(SejoursInstallationController::reponse).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    /** @throws ValidationEchouee sur {@code raison} plus longue que la colonne reçue de l'ADT */
    static Optional<String> raison(String brute) {
        Optional<String> raison = texte(brute);
        if (raison.filter(code -> code.length() > LONGUEUR_RAISON).isPresent()) {
            throw ValidationEchouee.surLeChamp("raison", RAISON_TROP_LONGUE);
        }
        return raison;
    }

    static CriteresSejours.Tri tri(String tri) {
        String demande = tri == null || tri.isBlank() ? "-admission" : tri;
        boolean estDescendant = demande.startsWith("-");
        String champ = demande.substring(estDescendant ? 1 : 0).toUpperCase(Locale.ROOT);
        return Arrays.stream(ChampTriSejour.values()).filter(valeur -> valeur.name().equals(champ)).findFirst()
                .map(valeur -> new CriteresSejours.Tri(valeur, estDescendant))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("tri", TRI_INVALIDE));
    }

    private static Optional<String> texte(String valeur) {
        return Optional.ofNullable(valeur).map(String::trim).filter(texte -> !texte.isEmpty());
    }

    private static SejourListeReponse reponse(SejourListeVue sejour) {
        return new SejourListeReponse(sejour.id(), sejour.patientId(), sejour.numeroVisite(), sejour.admisLe(), sejour.sortiLe().orElse(null),
                sejour.dureeJours(), SejourController.clinique(sejour.clinique()),
                new SejourListeReponse.ProfilReponse(sejour.profil().sexe().orElse(null), sejour.profil().age().orElse(null)));
    }
}

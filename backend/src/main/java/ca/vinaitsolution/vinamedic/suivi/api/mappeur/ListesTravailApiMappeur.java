package ca.vinaitsolution.vinamedic.suivi.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.suivi.api.dto.DestinataireSuiviReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.EntreeListeReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.ListeTravailReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.OptionsListesTravailReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.SuiviUsagerReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.UsagerListeReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.ValeursFiltresListeTravailReponse;
import ca.vinaitsolution.vinamedic.suivi.application.vue.DestinataireVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.EntreeListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.FichierListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.OptionsListesVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.SuiviUsagerVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ValeursFiltresListeVue;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.function.Function;

/** Vues des listes de travail et du suivi → réponses HTTP. */
public final class ListesTravailApiMappeur {

    static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private ListesTravailApiMappeur() {
    }

    public static <V, R> PageReponse<R> page(Page<V> page, Function<V, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static ListeTravailReponse liste(ListeTravailVue liste) {
        return new ListeTravailReponse(liste.id(), liste.nom(), liste.nature(), liste.uniteId().orElse(null),
                liste.specialiteCode().orElse(null), liste.version());
    }

    public static OptionsListesTravailReponse options(OptionsListesVue options) {
        return new OptionsListesTravailReponse(options.unites().stream().map(unite -> new OptionsListesTravailReponse
                        .UniteListeTravailReponse(unite.id(), unite.nom(), unite.installationId(), unite.installationNom())).toList(),
                options.specialites().stream().map(ListesTravailApiMappeur::code).toList());
    }

    public static UsagerListeReponse usager(UsagerListeVue usager) {
        UsagerListeVue.AlertesVue alertes = usager.alertes();
        return new UsagerListeReponse(usager.patientId(), usager.origine(),
                usager.entree().map(entree -> new UsagerListeReponse.EntreeUsagerListeReponse(entree.version(),
                        entree.annotation().orElse(null), entree.modifieeLe())).orElse(null),
                usager.sejour().map(ListesTravailApiMappeur::sejour).orElse(null),
                new UsagerListeReponse.AlertesUsagerListeReponse(alertes.ouvertes(), alertes.nouvellesDuJour(),
                        alertes.prioriteCode().orElse(null), alertes.prioriteRang().orElse(null)),
                usager.suivi().map(suivi -> new UsagerListeReponse.SuiviUsagerListeReponse(suivi.responsable().orElse(null),
                        suivi.depuis())).orElse(null));
    }

    public static EntreeListeReponse entree(EntreeListeVue entree) {
        return new EntreeListeReponse(entree.patientId(), entree.estRetire(), entree.annotation().orElse(null), entree.version());
    }

    public static SuiviUsagerReponse suivi(SuiviUsagerVue suivi) {
        return new SuiviUsagerReponse(suivi.estSuivi(), suivi.responsable().orElse(null), suivi.estMoi(), suivi.depuis().orElse(null),
                suivi.version().orElse(null));
    }

    public static DestinataireSuiviReponse destinataire(DestinataireVue destinataire) {
        return new DestinataireSuiviReponse(destinataire.id(), destinataire.nom());
    }

    public static ResponseEntity<byte[]> fichier(FichierListeVue fichier) {
        return ResponseEntity.ok().contentType(XLSX).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fichier.nom() + "." + fichier.format(), StandardCharsets.UTF_8).build().toString())
                .body(fichier.contenu());
    }

    private static UsagerListeReponse.SejourUsagerListeReponse sejour(UsagerListeVue.SejourVue sejour) {
        UsagerListeVue.Clinique clinique = sejour.clinique();
        return new UsagerListeReponse.SejourUsagerListeReponse(sejour.id(), sejour.installationId(), sejour.lieu().uniteId().orElse(null),
                sejour.lieu().depuis().orElse(null), sejour.periode().admisLe(), sejour.periode().sortiLe().orElse(null),
                sejour.periode().dureeJours(), clinique.specialite().map(ListesTravailApiMappeur::code).orElse(null),
                clinique.medecin().map(medecin -> new UsagerListeReponse.MedecinListeTravailReponse(medecin.code(), medecin.nom()))
                        .orElse(null), clinique.motif().map(ListesTravailApiMappeur::code).orElse(null), clinique.sexe().orElse(null),
                clinique.age().orElse(null));
    }

    public static ValeursFiltresListeTravailReponse valeursFiltres(ValeursFiltresListeVue valeurs) {
        return new ValeursFiltresListeTravailReponse(valeurs.medecins().stream()
                .map(medecin -> new UsagerListeReponse.MedecinListeTravailReponse(medecin.code(), medecin.nom())).toList(),
                valeurs.motifs().stream().map(ListesTravailApiMappeur::code).toList(),
                valeurs.specialites().stream().map(ListesTravailApiMappeur::code).toList());
    }

    private static OptionsListesTravailReponse.CodeListeTravailReponse code(UsagerListeVue.CodeVue code) {
        return new OptionsListesTravailReponse.CodeListeTravailReponse(code.code(), code.libelles());
    }
}

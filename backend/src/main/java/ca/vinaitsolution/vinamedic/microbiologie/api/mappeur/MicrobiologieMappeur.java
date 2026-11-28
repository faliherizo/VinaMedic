package ca.vinaitsolution.vinamedic.microbiologie.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.AntibiogrammeReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.AntimicrobienTesteReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.OrganismeAntibiogrammeReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.SensibiliteReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.VersionAntibiogrammeReponse;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeDetailVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Map;
import java.util.Optional;

/** Vues du module vers les réponses de l'API. */
public final class MicrobiologieMappeur {

    private MicrobiologieMappeur() {
    }

    public static PageReponse<AntibiogrammeReponse> antibiogrammes(Page<AntibiogrammeDetailVue> page) {
        return new PageReponse<>(page.elements().stream().map(MicrobiologieMappeur::antibiogramme).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    private static AntibiogrammeReponse antibiogramme(AntibiogrammeDetailVue detail) {
        AntibiogrammeVue vue = detail.antibiogramme();
        return new AntibiogrammeReponse(vue.id(), vue.resultat(), vue.identifiantSource(), vue.numeroIsolat(),
                vue.versions().stream().map(version -> version(version, detail)).toList());
    }

    private static VersionAntibiogrammeReponse version(AntibiogrammeVue.VersionVue version, AntibiogrammeDetailVue detail) {
        Optional<ValeurCatalogueVue> organisme = Optional.ofNullable(detail.organismes().get(version.organisme()));
        return new VersionAntibiogrammeReponse(version.numero(), version.statut(), new OrganismeAntibiogrammeReponse(
                version.organisme(), organisme.map(ValeurCatalogueVue::code).orElse(null),
                organisme.map(ValeurCatalogueVue::libelles).orElse(Map.of())), version.typeSpecimen(),
                version.sejour().orElse(null), version.preleveLe(), version.recuLe(), version.sensibilites().stream()
                .map(ligne -> sensibilite(ligne, Optional.ofNullable(detail.antimicrobiens().get(ligne.antimicrobien()))))
                .toList());
    }

    private static SensibiliteReponse sensibilite(AntibiogrammeVue.SensibiliteVue ligne, Optional<AntimicrobienPublieVue> antimicrobien) {
        return new SensibiliteReponse(new AntimicrobienTesteReponse(ligne.antimicrobien(),
                antimicrobien.map(AntimicrobienPublieVue::abreviation).orElse(null),
                antimicrobien.map(AntimicrobienPublieVue::libelles).orElse(Map.of())), ligne.interpretation(),
                ligne.valeur().orElse(null), ligne.unite().orElse(null), ligne.methode().orElse(null));
    }
}

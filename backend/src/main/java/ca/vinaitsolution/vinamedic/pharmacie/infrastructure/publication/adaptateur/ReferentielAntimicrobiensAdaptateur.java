package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.mappeur.AntimicrobienVueMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Port publié aux modules {@code consommation} et {@code decision} : les réponses « à une date » sont celles de l'agrégat ; un code
 * ou une voie mal formés valent « inconnu ».
 */
@Component
public class ReferentielAntimicrobiensAdaptateur implements ReferentielAntimicrobiens {

    private final AntimicrobienRepository antimicrobiens;

    public ReferentielAntimicrobiensAdaptateur(AntimicrobienRepository antimicrobiens) {
        this.antimicrobiens = antimicrobiens;
    }

    @Override
    public Optional<AntimicrobienPublieVue> parCode(LocataireId locataire, String code) {
        return charger(locataire, code).map(AntimicrobienVueMappeur::publie);
    }

    @Override
    public Optional<DddVue> dddEnVigueur(LocataireId locataire, String code, String voie, LocalDate jour) {
        if (!VoieAdministration.estValide(voie)) {
            return Optional.empty();
        }
        return charger(locataire, code).flatMap(antimicrobien -> antimicrobien.dddEnVigueurLe(new VoieAdministration(voie), jour))
                .map(AntimicrobienVueMappeur::ddd);
    }

    @Override
    public boolean estSousSurveillance(LocataireId locataire, String code, LocalDate jour) {
        return charger(locataire, code).map(antimicrobien -> antimicrobien.estSousSurveillanceLe(jour)).orElse(false);
    }

    private Optional<Antimicrobien> charger(LocataireId locataire, String code) {
        return CodeAntimicrobien.estValide(code) ? antimicrobiens.parCode(locataire, new CodeAntimicrobien(code)) : Optional.empty();
    }
}

package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AntimicrobienJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.DddReferenceJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.LibelleAntimicrobienJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.PeriodeSurveillanceJpa;

import java.util.stream.Collectors;

/** Lignes JPA → agrégat ; les objets valeur revalident ce que la base contient. */
public final class PharmaciePersistanceMappeur {

    private PharmaciePersistanceMappeur() {
    }

    public static Antimicrobien antimicrobien(AntimicrobienJpa ligne) {
        Antimicrobien.Identite identite = new Antimicrobien.Identite(new AntimicrobienId(ligne.id()),
                new LocataireId(ligne.locataireId()), new CodeAntimicrobien(ligne.code()));
        Antimicrobien.Description description = new Antimicrobien.Description(new Libelles(ligne.libelles().stream()
                .collect(Collectors.toMap(LibelleAntimicrobienJpa::langue, LibelleAntimicrobienJpa::libelle))),
                new Abreviation(ligne.abreviation()), new CodeAtc(ligne.codeAtc()));
        return new Antimicrobien(identite, description,
                ligne.ddd().stream().map(PharmaciePersistanceMappeur::ddd).toList(),
                ligne.surveillances().stream().map(PharmaciePersistanceMappeur::periode).toList());
    }

    private static DddReference ddd(DddReferenceJpa ligne) {
        return new DddReference(new VoieAdministration(ligne.voie()), new QuantiteDdd(ligne.quantite()),
                new UniteDose(ligne.unite()), ligne.effetDu());
    }

    private static PeriodeSurveillance periode(PeriodeSurveillanceJpa ligne) {
        return new PeriodeSurveillance(ligne.debut(), ligne.fin());
    }
}

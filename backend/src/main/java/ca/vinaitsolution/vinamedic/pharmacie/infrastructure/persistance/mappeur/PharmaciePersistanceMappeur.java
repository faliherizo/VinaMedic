package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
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
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.ParametresPharmacieJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.PeriodeSurveillanceJpa;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Lignes JPA → agrégats ; les objets valeur revalident ce que la base contient. */
public final class PharmaciePersistanceMappeur {

    private PharmaciePersistanceMappeur() {
    }

    public static Antimicrobien antimicrobien(AntimicrobienJpa ligne, List<DddReferenceJpa> ddd,
                                              List<PeriodeSurveillanceJpa> periodes) {
        Antimicrobien.Identite identite = new Antimicrobien.Identite(new AntimicrobienId(ligne.id()),
                new LocataireId(ligne.locataireId()), new CodeAntimicrobien(ligne.code()));
        Antimicrobien.Description description = new Antimicrobien.Description(
                Libelles.de(ligne.libelleFr(), Optional.ofNullable(ligne.libelleEn())), new Abreviation(ligne.abreviation()),
                new CodeAtc(ligne.codeAtc()));
        return new Antimicrobien(identite, description, new Antimicrobien.Historique(
                ddd.stream().map(PharmaciePersistanceMappeur::ddd).toList(),
                periodes.stream().map(periode -> new PeriodeSurveillance(periode.debut(), periode.fin())).toList()),
                revision(ligne.version(), ligne.modifiePar(), ligne.modifieLe()));
    }

    public static ParametresPharmacie parametres(ParametresPharmacieJpa ligne) {
        return new ParametresPharmacie(new LocataireId(ligne.locataireId()), new ParametresPharmacie.Designation(
                Optional.ofNullable(ligne.catalogueVoiesId()).map(CatalogueRef::new),
                Optional.ofNullable(ligne.catalogueUnitesId()).map(CatalogueRef::new)),
                revision(ligne.version(), ligne.modifiePar(), ligne.modifieLe()));
    }

    /** Révision relue en SQL : version, sujet de l'auteur (nul avant toute écriture), instant en millisecondes. */
    public static Revision revision(Object[] ligne) {
        return revision(((Number) ligne[0]).longValue(), (String) ligne[1], Instant.ofEpochMilli(((Number) ligne[2]).longValue()));
    }

    private static Revision revision(long version, String auteur, Instant le) {
        return new Revision(new VersionAgregat(version), Optional.ofNullable(auteur).map(Acteur::new), le);
    }

    private static DddReference ddd(DddReferenceJpa ligne) {
        return new DddReference(new VoieAdministration(ligne.voie()), new QuantiteDdd(ligne.quantite()),
                new UniteDose(ligne.unite()), ligne.effetDu());
    }
}

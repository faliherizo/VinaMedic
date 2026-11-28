package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.AntibiogrammeId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.AntibiogrammeJpa;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.SensibiliteJpa;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.VersionAntibiogrammeJpa;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Reconstitue l'agrégat depuis ses lignes enregistrées (en-tête, versions, lignes). */
public final class MicrobiologiePersistanceMappeur {

    private MicrobiologiePersistanceMappeur() {
    }

    public static Antibiogramme antibiogramme(AntibiogrammeJpa entete, List<VersionAntibiogrammeJpa> versions,
                                              List<SensibiliteJpa> lignes) {
        Map<Integer, List<Sensibilite>> parVersion = lignes.stream().collect(Collectors.groupingBy(SensibiliteJpa::numeroVersion,
                Collectors.mapping(MicrobiologiePersistanceMappeur::sensibilite, Collectors.toList())));
        return new Antibiogramme(new AntibiogrammeId(entete.id()), new LocataireId(entete.locataireId()),
                new Antibiogramme.Rattachement(new PatientRef(entete.patientId()), new ResultatRef(entete.resultatId()),
                        new OrigineAntibiogramme(entete.systemeSource(), entete.identifiantSource()),
                        new NumeroIsolat(entete.numeroIsolat()), entete.installationId()),
                versions.stream().map(version -> version(version, parVersion.getOrDefault(version.numero(), List.of()))).toList());
    }

    private static VersionAntibiogramme version(VersionAntibiogrammeJpa version, List<Sensibilite> sensibilites) {
        return new VersionAntibiogramme(version.numero(), StatutAntibiogramme.valueOf(version.statut()),
                new VersionAntibiogramme.Constats(version.organismeId(), version.typeSpecimenId(),
                        Optional.ofNullable(version.sejourId()), version.preleveLe(), sensibilites), version.recuLe());
    }

    private static Sensibilite sensibilite(SensibiliteJpa ligne) {
        return new Sensibilite(new CodeAntimicrobien(ligne.antimicrobienCode()), Interpretation.valueOf(ligne.interpretation()),
                Optional.ofNullable(ligne.valeur()).map(ValeurMesuree::new), Optional.ofNullable(ligne.unite()),
                Optional.ofNullable(ligne.methode()));
    }
}

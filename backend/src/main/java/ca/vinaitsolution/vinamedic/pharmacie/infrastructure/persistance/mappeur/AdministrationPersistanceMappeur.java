package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescripteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DoseAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescription;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AdministrationJpa;

import java.util.Optional;

/** Ligne JPA → ligne de l'historique du domaine. */
public final class AdministrationPersistanceMappeur {

    private AdministrationPersistanceMappeur() {
    }

    public static Administration administration(AdministrationJpa ligne) {
        DoseAdministree dose = new DoseAdministree(new AntimicrobienId(ligne.antimicrobienId()),
                new CodeAntimicrobien(ligne.antimicrobienCode()), new QuantiteAdministree(ligne.quantite()),
                new UniteDose(ligne.unite()), new VoieAdministration(ligne.voie()));
        Administration.Faits faits = new Administration.Faits(new PatientRef(ligne.patientId()),
                Optional.ofNullable(ligne.sejourId()).map(SejourRef::new), dose, ligne.administreeLe(),
                new Prescription(Optional.ofNullable(ligne.frequence()), Optional.ofNullable(ligne.ordonnanceSource()),
                        Optional.ofNullable(ligne.prescripteurSource()).map(identifiant -> new Prescripteur(identifiant,
                                Optional.ofNullable(ligne.prescripteurNom())))));
        return new Administration(new AdministrationId(ligne.id()), new LocataireId(ligne.locataireId()),
                new OrigineAdministration(new OrigineAdministration.CleSource(ligne.connecteur(), ligne.identifiantSource()),
                        ligne.systemeSource(), ligne.controle()),
                ActionAdministration.depuis(ligne.action()), Optional.ofNullable(ligne.clotureId()).map(AdministrationId::new),
                faits, ligne.recueLe());
    }
}

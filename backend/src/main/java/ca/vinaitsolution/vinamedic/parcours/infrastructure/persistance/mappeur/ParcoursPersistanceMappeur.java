package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur;

import java.util.Map;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa.SejourJpa;

import java.util.Optional;

/** Entités JPA ⇄ agrégat et vues du parcours. */
public final class ParcoursPersistanceMappeur {

    private ParcoursPersistanceMappeur() {
    }

    public static Sejour sejour(SejourJpa ligne) {
        Sejour sejour = new Sejour(new SejourId(ligne.id()), new LocataireId(ligne.locataireId()),
                new ContexteSejour(new PatientRef(ligne.patientId()), new InstallationRef(ligne.installationId()),
                        new NumeroVisite(ligne.numeroVisite())),
                new Sejour.Historique(ligne.mouvements().stream().map(mouvement -> new Mouvement(
                        new UniteRef(mouvement.uniteId()), mouvement.debut(), NatureMouvement.valueOf(mouvement.nature()),
                        Optional.ofNullable(mouvement.annuleLe()))).toList()));
        sejour.completerContexte(ParcoursCliniqueMappeur.versDomaine(ligne.clinique()));
        sejour.fixerProfil(new ProfilAdmission(Optional.ofNullable(ligne.sexeCode())
                .map(code -> new CodeSource(ligne.sexeSysteme() == null ? "" : ligne.sexeSysteme(), code)), Optional.ofNullable(ligne.ageAdmission())));
        return sejour;
    }

    /** Vue calculée par l'agrégat : sortie et localisation ne tiennent compte que des mouvements effectifs. */
    public static SejourVue vue(SejourJpa ligne) {
        Sejour sejour = sejour(ligne);
        return new SejourVue(ligne.id(), ligne.installationId(), ligne.numeroVisite(), ligne.admisLe(),
                new SejourVue.Etat(sejour.sortie(), sejour.localisation().map(UniteRef::valeur)),
                sejour.historique().mouvements().stream().map(mouvement -> new SejourVue.MouvementVue(
                        mouvement.unite().valeur(), mouvement.debut(), mouvement.nature().name(), mouvement.annuleLe()))
                        .toList(), clinique(sejour.clinique()));
    }

    /** Contexte clinique non traduit : la traduction des codes relève de l'application (ST-16 a). */
    static CliniqueVue clinique(ContexteClinique clinique) {
        return new CliniqueVue(clinique.medecinTraitant().map(medecin -> new CliniqueVue.MedecinVue(medecin.code().code(), medecin.nom())),
                clinique.specialite().map(code -> new CliniqueVue.CodeVue(code.systeme(), code.code(), Map.of())),
                clinique.raisonAdmission().map(code -> new CliniqueVue.CodeVue(code.systeme(), code.code(), Map.of())),
                clinique.diagnostic().map(diagnostic -> new CliniqueVue.DiagnosticVue(diagnostic.code(), diagnostic.libelle(),
                        diagnostic.systeme())));
    }
}

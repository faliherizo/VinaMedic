package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;

import java.time.LocalDateTime;
import java.util.UUID;

public final class ParcoursFabrique {

    public static final LocalDateTime ADMISSION = LocalDateTime.parse("2026-11-02T08:30");

    private ParcoursFabrique() {
    }

    public static Sejour sejour(LocataireId locataire, InstallationRef installation, String numero) {
        return Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(
                new PatientRef(UUID.randomUUID()), installation, new NumeroVisite(numero)),
                new Mouvement(new UniteRef(UUID.randomUUID()), ADMISSION, NatureMouvement.ADMISSION));
    }
}

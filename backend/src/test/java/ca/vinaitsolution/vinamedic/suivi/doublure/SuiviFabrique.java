package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Fabrique des essais du module suivi (VM-09). */
public final class SuiviFabrique {

    public static final Instant MAINTENANT = Instant.parse("2026-11-20T15:00:00Z");
    public static final Acteur PHARMACIENNE = new Acteur("pharmacienne");
    public static final Acteur COLLEGUE = new Acteur("collegue");

    private SuiviFabrique() {
    }

    public static ListeTravail liste(LocataireId locataire, String nom, PorteeListe portee) {
        return ListeTravail.creer(new ListeTravail.Identite(new ListeTravailId(UUID.randomUUID()), locataire), new NomListe(nom), portee,
                new ActionDatee(PHARMACIENNE, MAINTENANT));
    }

    public static EntreeListe entree(ListeTravail liste, UUID usager, boolean estRetiree, String annotation) {
        return EntreeListe.inscrire(new EntreeListe.Cle(liste.locataire(), liste.id(), new UsagerRef(usager)),
                new SaisieEntree(estRetiree, Optional.ofNullable(annotation).map(Annotation::new)), new ActionDatee(PHARMACIENNE, MAINTENANT));
    }

    public static SuiviUsager suivi(LocataireId locataire, UUID usager, Acteur responsable) {
        return SuiviUsager.prendreEnCharge(locataire, new UsagerRef(usager), responsable, new ActionDatee(PHARMACIENNE, MAINTENANT))
                .suivi();
    }

    public static Modification par(Acteur auteur, ListeTravail liste) {
        return new Modification(liste.revision().version(), auteur, MAINTENANT.plusSeconds(60));
    }

    public static Modification par(Acteur auteur, EntreeListe entree) {
        return new Modification(entree.revision().version(), auteur, MAINTENANT.plusSeconds(60));
    }

    public static Modification par(Acteur auteur, SuiviUsager suivi) {
        return new Modification(suivi.revision().version(), auteur, MAINTENANT.plusSeconds(60));
    }
}

package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NaturePortee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.EntreeListeJpa;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.ListeTravailJpa;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.SuiviUsagerJpa;

import java.time.Instant;
import java.util.Optional;

/** Agrégats du module suivi ↔ lignes JPA ; la révision suit les colonnes communes (ADR 0040). */
public final class SuiviPersistanceMappeur {

    private SuiviPersistanceMappeur() {
    }

    public static ListeTravailJpa.Ligne ligne(ListeTravail liste) {
        PorteeListe portee = liste.portee();
        return new ListeTravailJpa.Ligne(liste.locataire().valeur(), liste.id().valeur(), liste.nom().valeur(), portee.nature().name(),
                portee.unite().orElse(null), portee.specialite().orElse(null), revision(liste.revision()));
    }

    public static ListeTravail liste(ListeTravailJpa.Ligne ligne) {
        PorteeListe portee = new PorteeListe(NaturePortee.valueOf(ligne.naturePortee()), Optional.ofNullable(ligne.uniteId()),
                Optional.ofNullable(ligne.specialiteCode()));
        return new ListeTravail(new ListeTravailId(ligne.id()), new LocataireId(ligne.locataireId()), new NomListe(ligne.nom()), portee,
                revision(ligne.revision()));
    }

    public static EntreeListeJpa.Ligne ligne(EntreeListe entree) {
        EntreeListe.Cle cle = entree.cle();
        return new EntreeListeJpa.Ligne(cle.locataire().valeur(), cle.liste().valeur(), cle.usager().valeur(), entree.estRetiree(),
                entree.annotation().map(Annotation::texte).orElse(null), revision(entree.revision()));
    }

    public static EntreeListe entree(EntreeListeJpa.Ligne ligne) {
        EntreeListe.Cle cle = new EntreeListe.Cle(new LocataireId(ligne.locataireId()), new ListeTravailId(ligne.listeId()),
                new UsagerRef(ligne.patientId()));
        return new EntreeListe(cle, ligne.estRetiree(), Optional.ofNullable(ligne.annotation()).map(Annotation::new),
                revision(ligne.revision()));
    }

    public static SuiviUsagerJpa.Ligne ligne(SuiviUsager suivi) {
        return new SuiviUsagerJpa.Ligne(suivi.locataire().valeur(), suivi.usager().valeur(), suivi.responsable().sujet(),
                suivi.depuis(), revision(suivi.revision()));
    }

    public static SuiviUsager suivi(SuiviUsagerJpa.Ligne ligne) {
        return new SuiviUsager(new LocataireId(ligne.locataireId()), new UsagerRef(ligne.patientId()), new Acteur(ligne.responsable()),
                ligne.depuis(), revision(ligne.revision()));
    }

    /** Révision lue d'une ligne {@code (version, modifie_par, modifie_le)}. */
    public static Revision revision(long version, String auteur, Instant le) {
        return revision(new ListeTravailJpa.Revision(version, auteur, le));
    }

    private static ListeTravailJpa.Revision revision(Revision revision) {
        return new ListeTravailJpa.Revision(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElse(null), revision.le());
    }

    private static Revision revision(ListeTravailJpa.Revision revision) {
        return new Revision(new VersionAgregat(revision.version()), Optional.ofNullable(revision.modifiePar()).map(Acteur::new),
                revision.modifieLe());
    }
}

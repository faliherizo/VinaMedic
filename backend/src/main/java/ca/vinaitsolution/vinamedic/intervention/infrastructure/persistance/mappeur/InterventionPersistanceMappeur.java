package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.AlerteRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NatureEntree;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.EntreeJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.InterventionJpa;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Intervention du domaine ⇄ lignes JPA (intervention, entrées). */
@Component
public class InterventionPersistanceMappeur {

    public InterventionJpa intervention(Intervention intervention) {
        Intervention.Identite identite = intervention.identite();
        EntreeHistorique consignation = intervention.consignation();
        Revision revision = intervention.revision();
        return new InterventionJpa(new InterventionJpa.Identite(identite.locataire().valeur(), identite.id().valeur(),
                identite.patient().valeur(), identite.alerte().map(AlerteRef::valeur).orElse(null), intervention.du()),
                etat(intervention), new InterventionJpa.Revision(consignation.ecriture().le(), consignation.ecriture().par().sujet(),
                revision.version().numero(), revision.auteur().map(Acteur::sujet).orElse(null), revision.le()));
    }

    public InterventionJpa.Etat etat(Intervention intervention) {
        return new InterventionJpa.Etat(intervention.type().code(), intervention.resultat().map(CodeValeur::code).orElse(null),
                intervention.recommandation().valeur(), intervention.dernierSuiviDu().orElse(null), intervention.historique().size());
    }

    public EntreeJpa entree(Intervention intervention, EntreeHistorique entree) {
        EntreeHistorique.Valeurs valeurs = entree.valeurs();
        return new EntreeJpa(new EntreeJpa.Ligne(intervention.locataire().valeur(), intervention.id().valeur(), entree.rang(),
                entree.nature().name(), entree.datee(), entree.ecriture().le(), entree.ecriture().par().sujet(),
                valeurs.type().map(CodeValeur::code).orElse(null), valeurs.resultat().map(CodeValeur::code).orElse(null),
                valeurs.texte().map(Texte::valeur).orElse(null), entree.motif().map(Texte::valeur).orElse(null)));
    }

    public Intervention intervention(InterventionJpa ligne, List<EntreeJpa> entrees) {
        InterventionJpa.Identite identite = ligne.identite();
        InterventionJpa.Revision revision = ligne.revision();
        return new Intervention(new Intervention.Identite(new InterventionId(identite.id()), new LocataireId(identite.locataireId()),
                new PatientRef(identite.patientId()), Optional.ofNullable(identite.alerteId()).map(AlerteRef::new)),
                entrees.stream().map(EntreeJpa::ligne).map(InterventionPersistanceMappeur::entree).toList(),
                revision(revision.version(), revision.modifiePar(), revision.modifieLe()));
    }

    private static EntreeHistorique entree(EntreeJpa.Ligne ligne) {
        return new EntreeHistorique(ligne.rang(), NatureEntree.valueOf(ligne.nature()), ligne.datee(),
                new EntreeHistorique.Ecriture(ligne.le(), new Acteur(ligne.par())), new EntreeHistorique.Valeurs(
                Optional.ofNullable(ligne.typeCode()).map(CodeValeur::new), Optional.ofNullable(ligne.resultatCode()).map(CodeValeur::new),
                Optional.ofNullable(ligne.texte()).map(Texte::new)), Optional.ofNullable(ligne.motif()).map(Texte::new));
    }

    public static Revision revision(long version, String auteur, Instant le) {
        return new Revision(new VersionAgregat(version), Optional.ofNullable(auteur).map(Acteur::new), le);
    }
}

package ca.vinaitsolution.vinamedic.rapport.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CodeModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.LibellesRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Modèles de rapport des essais (VM-15). */
public final class RapportFabrique {

    public static final Acteur SUPERUTILISATRICE = new Acteur("superutilisatrice");
    public static final Acteur PHARMACIEN = new Acteur("pharmacien");
    public static final Instant CREE_LE = Instant.parse("2026-06-15T14:00:00Z");
    public static final Instant MODIFIE_LE = Instant.parse("2026-06-16T09:00:00Z");

    public static final ModeleRapport.Definition CONSOMMATION_90_JOURS = new ModeleRapport.Definition(
            new LibellesRapport(Map.of("fr-CA", "Consommation 90 jours", "en-CA", "90-day use")),
            new CriteresRapport(TypeRapport.CONSOMMATION, new FiltresRapport(Map.of("classesAtc", Set.of("J01D", "J01C"))),
                    Optional.of("CLASSE_ATC")), PeriodeModele.glissante(90));

    public static final ModeleRapport.Definition INTERVENTIONS_ANNEE = new ModeleRapport.Definition(
            new LibellesRapport(Map.of("fr-CA", "Interventions de l'année")),
            new CriteresRapport(TypeRapport.INTERVENTIONS, FiltresRapport.AUCUN, Optional.empty()),
            PeriodeModele.fixe(new PeriodeRapport(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-12-31"))));

    private RapportFabrique() {
    }

    public static ModeleRapport modele(LocataireId locataire, String code) {
        return ModeleRapport.creer(new ModeleRapport.Identite(new ModeleRapportId(UUID.randomUUID()), locataire,
                new CodeModeleRapport(code)), CONSOMMATION_90_JOURS, SUPERUTILISATRICE, CREE_LE);
    }

    public static Modification modification(VersionAgregat versionLue, Acteur auteur) {
        return new Modification(versionLue, auteur, MODIFIE_LE);
    }
}

package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Correction motivée d'une DDD déjà en vigueur : nouvelle quantité et unité pour la même voie et la même date d'effet, sur la
 * version lue (VM-01-R, CA-2 ; ADR 0057).
 */
public record CorrigerDddCommande(LocataireId locataire, AntimicrobienId id, Dose dose, String motif, VersionAgregat versionLue,
                                  Acteur auteur) {

    /** La DDD corrigée telle que saisie : sa voie, sa date d'effet (inchangées) et ses nouvelles quantité et unité. */
    public record Dose(String voie, LocalDate effetDu, BigDecimal quantite, String unite) {
    }
}

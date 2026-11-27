package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DDD de référence d'une voie, en vigueur à partir de {@code effetDu} (VM-01, CA-3 ; EF-19). */
public record DefinirDddCommande(LocataireId locataire, AntimicrobienId id, String voie, BigDecimal quantite, String unite,
                                 LocalDate effetDu) {
}

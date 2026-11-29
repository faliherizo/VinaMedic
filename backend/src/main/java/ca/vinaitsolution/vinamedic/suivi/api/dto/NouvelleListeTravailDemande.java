package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.UUID;

/** Création d'une liste : nom, nature de la portée, et l'unité (UNITE) ou le code de spécialité (SPECIALITE). */
public record NouvelleListeTravailDemande(String nom, String nature, UUID uniteId, String specialiteCode) {
}

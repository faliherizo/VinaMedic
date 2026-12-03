import { describe, expect, it } from "vitest";
import type { Depot } from "../modele/Depot";
import { demandeDepot, estRejouable } from "./depots";

const DEPOT: Depot = { id: "d-1", noteId: "n-1", version: 1, versionRemplacee: null, strategie: "HL7_MDM", statut: "ECHEC", tentatives: 5,
  motif: null, creeLe: "2026-12-02T15:00:00Z", traiteLe: null };

describe("règles du dépôt au dossier (VM-13c)", () => {
  it.each([["ECHEC", true], ["EN_ATTENTE", false], ["DEPOSE", false]])("rejoue un dépôt %s : %s", (statut, attendu) => {
    // Act
    const rejouable = estRejouable({ ...DEPOT, statut });

    // Assert
    expect(rejouable).toBe(attendu);
  });

  it("transmet la destination HL7 nettoyée", () => {
    // Act
    const demande = demandeDepot({ strategie: "HL7_MDM", hote: " moteur.cisss.qc.ca ", port: " 2575 ", estTls: true });

    // Assert
    expect(demande).toEqual({ strategie: "HL7_MDM", hote: "moteur.cisss.qc.ca", port: 2575, estTls: true });
  });

  it("laisse vides l'hôte absent et le port non numérique pour que le serveur nomme le champ", () => {
    // Act
    const demande = demandeDepot({ strategie: "HL7_MDM", hote: " ", port: "25a", estTls: false });

    // Assert
    expect(demande).toEqual({ strategie: "HL7_MDM", hote: null, port: null, estTls: false });
  });

  it("ne transmet aucune destination hors HL7", () => {
    // Act
    const demande = demandeDepot({ strategie: "RECUPERATION", hote: "moteur", port: "2575", estTls: true });

    // Assert
    expect(demande).toEqual({ strategie: "RECUPERATION", hote: null, port: null, estTls: false });
  });
});

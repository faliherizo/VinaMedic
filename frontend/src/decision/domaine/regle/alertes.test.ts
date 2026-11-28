import { describe, expect, it } from "vitest";
import type { Alerte } from "../modele/Decision";
import { actionsPermises, aujourdhui, lendemain, libellePriorite, nombreNouvellesDuJour } from "./alertes";

const ALERTE: Alerte = {
  id: "a1", patientId: "p1", regle: { id: "r1", code: "DUREE", libelles: { "fr-CA": "Durée" } }, strategie: "DUREE_DEPASSEE",
  nature: "ALERTE", priorite: { code: "URGENTE", rang: 1 }, etat: "NOUVELLE", estNouvelleDuJour: true, reporteeAu: null,
  motif: { code: "decision.motif.duree-depassee", arguments: { molecule: "MERO", jours: "9", seuil: "7" } },
  suggestion: { "fr-CA": "Réévaluer" }, constateLe: "2026-11-28T10:00:00Z", version: 0,
};

describe("règles des alertes (EF-11)", () => {
  it("nomme la priorité par l'échelle du tenant, dans la langue demandée", () => {
    // Arrange
    const echelle = [{ code: "URGENTE", rang: 1, libelles: { "fr-CA": "Urgente", "en-CA": "Urgent" } }];

    // Act
    const libelle = libellePriorite(ALERTE.priorite, echelle, "en-CA");

    // Assert
    expect(libelle).toBe("Urgent");
  });

  it("garde le code d'une priorité retirée de l'échelle", () => {
    // Act
    const libelle = libellePriorite({ code: "RETIREE", rang: 9999 }, [], "fr-CA");

    // Assert
    expect(libelle).toBe("RETIREE");
  });

  it("compte les nouvelles du jour de la page", () => {
    // Act
    const nombre = nombreNouvellesDuJour([ALERTE, { ...ALERTE, id: "a2", estNouvelleDuJour: false }]);

    // Assert
    expect(nombre).toBe(1);
  });

  it("donne le lendemain d'un jour, fin de mois comprise", () => {
    // Act
    const jour = lendemain("2026-11-30");

    // Assert
    expect(jour).toBe("2026-12-01");
  });

  it("donne aujourd'hui au format ISO", () => {
    // Act
    const jour = aujourdhui(new Date(2026, 10, 28, 12, 0));

    // Assert
    expect(jour).toBe("2026-11-28");
  });

  it("ne propose que les actions permises par l'état", () => {
    // Act
    const permises = [actionsPermises(ALERTE), actionsPermises({ ...ALERTE, etat: "VUE" }), actionsPermises({ ...ALERTE, etat: "TRAITEE" })];

    // Assert
    expect(permises).toEqual([{ vue: true, report: true, impertinence: true }, { vue: false, report: true, impertinence: true },
      { vue: false, report: false, impertinence: false }]);
  });
});

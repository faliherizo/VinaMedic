import { describe, expect, it } from "vitest";
import { aujourdhui, filtresDeLUsager, jourLisible, libelleValeur, valeursEnVigueur } from "./interventions";

describe("règles de l'écran des interventions (VM-12)", () => {
  it("prend l'usager de l'adresse pour filtre initial, sans autre filtre", () => {
    // Act
    const filtres = [filtresDeLUsager("p-1"), filtresDeLUsager(null)];

    // Assert
    expect(filtres).toEqual([{ patientId: "p-1", type: "", resultat: "", enAttente: false },
      { patientId: "", type: "", resultat: "", enAttente: false }]);
  });

  it("ne propose que les valeurs en vigueur", () => {
    // Arrange
    const valeurs = [{ code: "A", libelles: {}, estEnVigueur: true }, { code: "B", libelles: {}, estEnVigueur: false }];

    // Act
    const proposees = valeursEnVigueur(valeurs);

    // Assert
    expect(proposees.map((valeur) => valeur.code)).toEqual(["A"]);
  });

  it("traduit une valeur, sinon garde son code", () => {
    // Arrange
    const valeur = { code: "ARRET", libelles: { "fr-CA": "Arrêt", "en-CA": "Stop" } };

    // Act
    const libelles = [libelleValeur(valeur, "en-CA"), libelleValeur({ code: "X", libelles: {} }, "fr-CA")];

    // Assert
    expect(libelles).toEqual(["Stop", "X"]);
  });

  it("date le jour du poste au format ISO et l'écrit en toutes lettres", () => {
    // Arrange
    const instant = new Date(2026, 10, 28, 23, 30);

    // Act
    const jour = aujourdhui(instant);

    // Assert
    expect(jour).toBe("2026-11-28");
    expect(jourLisible(jour, "fr-CA")).toBe("28 novembre 2026");
  });
});

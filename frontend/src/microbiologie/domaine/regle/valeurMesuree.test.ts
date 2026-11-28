import { describe, expect, it } from "vitest";
import { detailMesure, valeurMesuree } from "./valeurMesuree";

describe("valeurMesuree", () => {
  it.each([
    ["<=0.5", "fr-CA", "≤ 0,5"],
    ["<=0.5", "en-CA", "≤ 0.5"],
    [">=16", "fr-CA", "≥ 16"],
    ["<2", "fr-CA", "< 2"],
    [">32", "fr-CA", "> 32"],
    ["=1", "fr-CA", "1"],
    ["0.125", "fr-CA", "0,125"],
    ["22", "en-CA", "22"],
  ])("écrit %s selon la langue %s : « %s »", (valeur, langue, attendu) => {
    // Act
    const ecrite = valeurMesuree(valeur, langue);

    // Assert
    expect(ecrite).toBe(attendu);
  });

  it.each([["<=", "comparateur sans nombre"], ["8 µg", "unité collée"], ["1.2.3", "deux séparateurs"]])(
    "rend telle que reçue une valeur d'une autre forme (%s, %s), jamais devinée", (valeur) => {
      // Act
      const ecrite = valeurMesuree(valeur, "fr-CA");

      // Assert
      expect(ecrite).toBe(valeur);
    });
});

describe("detailMesure", () => {
  it.each([
    [{ valeur: "<=8", unite: "mg/L", methode: "MIC" }, "≤ 8 mg/L · MIC"],
    [{ valeur: "22", unite: null, methode: "DISQUE" }, "22 · DISQUE"],
    [{ valeur: null, unite: "mg/L", methode: null }, "mg/L"],
    [{ valeur: null, unite: null, methode: "MIC" }, "MIC"],
    [{ valeur: null, unite: null, methode: null }, ""],
  ])("joint les éléments transmis de %o : « %s »", (mesure, attendu) => {
    // Act
    const detail = detailMesure(mesure, "fr-CA");

    // Assert
    expect(detail).toBe(attendu);
  });
});

import { describe, expect, it } from "vitest";
import { formaterCentieme, formaterEntier, formaterJour, libelleLieu, libelleMolecule } from "./formatage";

const PTZ = { code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" },
  classeAtc: "J01CR05" };

describe("formatage de la consommation", () => {
  it.each([
    ["fr-CA", 410.0476, "410,05"],
    ["en-CA", 410.0476, "410.05"],
    ["fr-CA", 2, "2,00"],
    ["en-CA", 1529.5, "1,529.50"],
  ])("écrit au centième selon la langue (%s, %d)", (langue, valeur, attendu) => {
    // Act
    const texte = formaterCentieme(valeur, langue);

    // Assert
    expect(texte.replace(/\s/gu, " ")).toBe(attendu.replace(/\s/gu, " "));
  });

  it("écrit un compte entier avec le séparateur de milliers de la langue", () => {
    // Act
    const texte = formaterEntier(60000, "en-CA");

    // Assert
    expect(texte).toBe("60,000");
  });

  it("écrit une date en toutes lettres, sans décalage de fuseau", () => {
    // Act
    const texte = formaterJour("2026-07-04", "fr-CA");

    // Assert
    expect(texte).toBe("4 juillet 2026");
  });

  it.each([
    ["fr-CA", PTZ, "PTZ — Pipéracilline-tazobactam"],
    ["en-CA", PTZ, "PTZ — Piperacillin-tazobactam"],
    ["fr-CA", { ...PTZ, abreviation: null }, "Pipéracilline-tazobactam"],
    ["fr-CA", { ...PTZ, abreviation: "Ceftriaxone", libelles: { "fr-CA": "Ceftriaxone" } }, "Ceftriaxone"],
    ["fr-CA", { ...PTZ, abreviation: null, libelles: {} }, "PIP-TAZO"],
  ])("nomme une molécule en %s par son abréviation et son libellé", (langue, molecule, attendu) => {
    // Act
    const libelle = libelleMolecule(molecule, langue);

    // Assert
    expect(libelle).toBe(attendu);
  });

  it.each([
    [{ id: "u", code: "A", nom: "Unité A" }, "Unité A"],
    [{ id: "u", code: "A", nom: null }, "A"],
    [{ id: "u", code: null, nom: null }, null],
  ])("nomme un lieu par son nom, à défaut son code", (lieu, attendu) => {
    // Act
    const libelle = libelleLieu(lieu);

    // Assert
    expect(libelle).toBe(attendu);
  });
});

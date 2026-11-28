import { describe, expect, it } from "vitest";
import type { Strategie } from "../modele/Decision";
import { parametresSaisis, resumeParametres, typeDeChamp } from "./parametres";

const DUREE: Strategie = {
  code: "DUREE_DEPASSEE", nature: "ALERTE", parametres: [
    { nom: "molecules", type: "MOLECULES", estObligatoire: false, minimum: null, maximum: null },
    { nom: "dureeMaxJours", type: "ENTIER", estObligatoire: true, minimum: 1, maximum: 90 },
  ],
};

describe("paramètres d'une stratégie (EF-23)", () => {
  it("saisit un nombre pour un entier et du texte pour une liste de codes", () => {
    // Act
    const types = DUREE.parametres.map(typeDeChamp);

    // Assert
    expect(types).toEqual(["text", "number"]);
    expect(typeDeChamp({ nom: "dose", type: "DECIMAL", estObligatoire: false, minimum: null, maximum: null })).toBe("number");
  });

  it("ne garde que les paramètres saisis de la stratégie", () => {
    // Arrange
    const saisies: Record<string, string> = { "parametres.molecules": "  ", "parametres.dureeMaxJours": " 7 " };

    // Act
    const parametres = parametresSaisis(DUREE, (nom) => saisies[nom] ?? "");

    // Assert
    expect(parametres).toEqual({ dureeMaxJours: "7" });
  });

  it("ne saisit aucun paramètre sans stratégie choisie", () => {
    // Act
    const parametres = parametresSaisis(undefined, () => "7");

    // Assert
    expect(parametres).toEqual({});
  });

  it("résume les paramètres d'une version", () => {
    // Act
    const resume = resumeParametres({ classesAtc: "J01DH", dureeMaxJours: "7" });

    // Assert
    expect(resume).toBe("classesAtc = J01DH ; dureeMaxJours = 7");
  });
});

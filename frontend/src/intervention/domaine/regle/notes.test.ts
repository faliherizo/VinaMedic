import { describe, expect, it } from "vitest";
import { instantLisible, libelleEnLangue, libellesSaisis, modelesActifs, versionCourante } from "./notes";

describe("règles des notes (VM-13)", () => {
  it("prend le libellé de la langue, sinon le français, sinon le code", () => {
    // Act
    const libelles = [libelleEnLangue({ "fr-CA": "Révision", "en-CA": "Review" }, "en-CA", "R"),
      libelleEnLangue({ "fr-CA": "Révision" }, "en-CA", "R"), libelleEnLangue({}, "en-CA", "R")];

    // Assert
    expect(libelles).toEqual(["Review", "Révision", "R"]);
  });

  it("écrit un instant en date et heure lisibles", () => {
    // Act
    const texte = instantLisible("2026-11-30T17:00:00Z", "fr-CA");

    // Assert
    expect(texte).toMatch(/2026/);
  });

  it("ne garde que les modèles actifs", () => {
    // Act
    const actifs = modelesActifs([{ id: "1", code: "A", libelles: {}, typeDocument: "T", corps: "x", estActif: true, version: 0 },
      { id: "2", code: "B", libelles: {}, typeDocument: "T", corps: "x", estActif: false, version: 0 }]);

    // Assert
    expect(actifs.map((modele) => modele.code)).toEqual(["A"]);
  });

  it("omet le libellé anglais laissé vide", () => {
    // Act
    const libelles = [libellesSaisis("Révision", "  "), libellesSaisis("Révision", "Review")];

    // Assert
    expect(libelles).toEqual([{ "fr-CA": "Révision" }, { "fr-CA": "Révision", "en-CA": "Review" }]);
  });

  it("rend la dernière version d'une note", () => {
    // Act
    const courante = versionCourante({ id: "n", interventionId: "i", typeDocument: "T", etat: "BROUILLON", signatures: [], version: 1,
      versions: [{ no: 1, contenu: "a", par: "p", le: "x" }, { no: 2, contenu: "b", par: "p", le: "y" }] });

    // Assert
    expect(courante.no).toBe(2);
  });

  it("refuse une note sans version", () => {
    // Act & Assert
    expect(() => versionCourante({ id: "n", interventionId: "i", typeDocument: "T", etat: "BROUILLON", signatures: [], version: 0,
      versions: [] })).toThrow("Note sans version");
  });
});

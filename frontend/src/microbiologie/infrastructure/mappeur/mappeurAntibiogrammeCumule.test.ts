import { describe, expect, it } from "vitest";
import type { AntibiogrammeCumuleDto } from "../dto/AntibiogrammeCumuleDto";
import {
  versAntibiogrammeCumule, versDemandeParametresCumul, versOptionsCumul, versParametresCumul,
} from "./mappeurAntibiogrammeCumule";

const DTO: AntibiogrammeCumuleDto = {
  du: "2026-01-01", au: "2026-06-30", seuilMinimal: 3, versionParametres: 2, premiersIsolats: 6,
  organismes: [{ id: "ecoli", code: "ECOLI", libelles: { "fr-CA": "Escherichia coli" }, isolats: 5 }, { id: "retire", isolats: 1 }],
  antimicrobiens: [{ code: "CEFTRI", abreviation: "CRO", libelles: { "fr-CA": "Ceftriaxone" }, classeAtc: "J01DD" }, { code: "MERO" }],
  cases: [
    { organismeId: "ecoli", antimicrobien: "CEFTRI", testes: 5, sensibles: 3, intermediaires: 1, resistants: 1, pourcentageSensible: 60,
      sousSeuil: false },
    { organismeId: "retire", antimicrobien: "MERO", testes: 1, sensibles: 1, intermediaires: 0, resistants: 0, pourcentageSensible: 100,
      sousSeuil: true },
    { organismeId: "ecoli", antimicrobien: "MERO", testes: 3, sensibles: 3, intermediaires: 0, resistants: 0, sousSeuil: false },
  ],
};

describe("mappeurAntibiogrammeCumule", () => {
  it("complète les champs facultatifs absents du JSON", () => {
    // Act
    const cumul = versAntibiogrammeCumule(DTO);

    // Assert
    expect(cumul.organismes).toEqual([{ id: "ecoli", code: "ECOLI", libelles: { "fr-CA": "Escherichia coli" }, isolats: 5 },
      { id: "retire", code: null, libelles: {}, isolats: 1 }]);
    expect(cumul.antimicrobiens).toEqual([{ code: "CEFTRI", abreviation: "CRO", libelles: { "fr-CA": "Ceftriaxone" }, classeAtc: "J01DD" },
      { code: "MERO", abreviation: null, libelles: {}, classeAtc: null }]);
    expect(cumul).toMatchObject({ du: "2026-01-01", au: "2026-06-30", seuilMinimal: 3, versionParametres: 2, premiersIsolats: 6 });
  });

  it("ne garde jamais de % S sur une case sous le seuil, et rend nul un % S absent (R-8)", () => {
    // Act
    const cumul = versAntibiogrammeCumule(DTO);

    // Assert
    expect(cumul.cases.map((cas) => cas.pourcentageSensible)).toEqual([60, null, null]);
    expect(cumul.cases[0]).toEqual({ organismeId: "ecoli", antimicrobien: "CEFTRI", testes: 5, sensibles: 3, intermediaires: 1,
      resistants: 1, pourcentageSensible: 60, sousSeuil: false });
  });

  it("lit les options proposées aux filtres", () => {
    // Act
    const options = versOptionsCumul({ installations: [{ id: "i-1", nom: "Hôpital" }], unites: [{ id: "u-1", installationId: "i-1", nom: "4N" }],
      typesSpecimen: [{ id: "s-1", code: "SANG" }], organismes: [{ id: "o-1", code: "ECOLI", libelles: { "fr-CA": "E. coli" } }],
      antimicrobiens: [{ code: "VANCO", classeAtc: "J01XA" }], classesAtc: ["J01XA"] });

    // Assert
    expect(options).toEqual({ installations: [{ id: "i-1", nom: "Hôpital" }], unites: [{ id: "u-1", installationId: "i-1", nom: "4N" }],
      typesSpecimen: [{ id: "s-1", code: "SANG", libelles: {} }], organismes: [{ id: "o-1", code: "ECOLI", libelles: { "fr-CA": "E. coli" } }],
      antimicrobiens: [{ code: "VANCO", abreviation: null, libelles: {}, classeAtc: "J01XA" }], classesAtc: ["J01XA"] });
  });

  it("lit les paramètres en vigueur et leur version", () => {
    // Act
    const parametres = versParametresCumul({ seuilMinimal: 30, specimensDepistage: ["s-1"], version: 4, specimens: [{ id: "s-1", code: "ERV" }] });

    // Assert
    expect(parametres).toEqual({ seuilMinimal: 30, specimensDepistage: ["s-1"], version: 4, specimens: [{ id: "s-1", code: "ERV", libelles: {} }] });
  });

  it("écrit la demande de définition", () => {
    // Act
    const demande = versDemandeParametresCumul({ seuilMinimal: 10, specimensDepistage: ["s-2"] });

    // Assert
    expect(demande).toEqual({ seuilMinimal: 10, specimensDepistage: ["s-2"] });
  });
});

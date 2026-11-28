import { describe, expect, it } from "vitest";
import type { AntibiogrammeCumule, CaseCumulee } from "../modele/AntibiogrammeCumule";
import { estVide, formaterDate, formaterPourcentage, lignesCumulees } from "./grilleCumulee";

function cas(organismeId: string, antimicrobien: string, autres: Partial<CaseCumulee>): CaseCumulee {
  return { organismeId, antimicrobien, testes: 5, sensibles: 3, intermediaires: 1, resistants: 1, pourcentageSensible: 60,
    sousSeuil: false, ...autres };
}

const CUMUL: AntibiogrammeCumule = {
  du: "2026-01-01", au: "2026-06-30", seuilMinimal: 3, versionParametres: 1, premiersIsolats: 6,
  organismes: [{ id: "ecoli", code: "ECOLI", libelles: {}, isolats: 5 }, { id: "saur", code: "SAUR", libelles: {}, isolats: 1 }],
  antimicrobiens: [{ code: "CEFTRI", abreviation: null, libelles: {}, classeAtc: "J01DD" },
    { code: "VANCO", abreviation: null, libelles: {}, classeAtc: "J01XA" }],
  cases: [cas("ecoli", "CEFTRI", {}), cas("saur", "VANCO", { testes: 1, sousSeuil: true, pourcentageSensible: null }),
    cas("saur", "CEFTRI", { testes: 4, sousSeuil: false, pourcentageSensible: null })],
};

describe("grilleCumulee", () => {
  it("croise organismes (lignes) et antimicrobiens (colonnes) dans l'ordre servi ; une case absente n'est pas testée", () => {
    // Act
    const lignes = lignesCumulees(CUMUL);

    // Assert
    expect(lignes.map((ligne) => ligne.organisme.id)).toEqual(["ecoli", "saur"]);
    expect(lignes[0]?.cellules).toEqual([{ antimicrobien: "CEFTRI", contenu: { nature: "rendue", pourcentage: 60, testes: 5 } },
      { antimicrobien: "VANCO", contenu: { nature: "nonTestee" } }]);
  });

  it("masque une case sous le seuil, et toute case sans % S servi, en gardant le nombre d'isolats testés (R-8)", () => {
    // Act
    const lignes = lignesCumulees(CUMUL);

    // Assert
    expect(lignes[1]?.cellules).toEqual([{ antimicrobien: "CEFTRI", contenu: { nature: "sousSeuil", testes: 4 } },
      { antimicrobien: "VANCO", contenu: { nature: "sousSeuil", testes: 1 } }]);
  });

  it.each([[{ premiersIsolats: 0 }, true], [{ organismes: [] }, true], [{}, false]])("dit vide un périmètre sans isolat : %o", (autres, attendu) => {
    // Act
    const vide = estVide({ ...CUMUL, ...autres });

    // Assert
    expect(vide).toBe(attendu);
  });

  it.each([
    [66.67, "fr-CA", "66,67 %"], [60, "fr-CA", "60 %"], [12.5, "fr-CA", "12,5 %"], [100, "en-CA", "100%"], [66.67, "en-CA", "66.67%"],
  ])("formate %d en %s : « %s »", (valeur, langue, attendu) => {
    // Act
    const texte = formaterPourcentage(valeur, langue);

    // Assert
    expect(texte.replace(/\s/gu, " ")).toBe(attendu);
  });

  it.each([["2026-06-30", "fr-CA", "30 juin 2026"], ["2026-01-01", "en-CA", "January 1, 2026"], ["30/06/2026", "fr-CA", "30/06/2026"]])(
    "écrit la date %s en %s : « %s »", (iso, langue, attendu) => {
      // Act
      const texte = formaterDate(iso, langue);

      // Assert
      expect(texte).toBe(attendu);
    });
});

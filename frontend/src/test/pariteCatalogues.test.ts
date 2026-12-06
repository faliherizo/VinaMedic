import { describe, expect, it } from "vitest";
import enCA from "../commun/i18n/ressources/en-CA.json";
import frCA from "../commun/i18n/ressources/fr-CA.json";

/*
 * Parité des catalogues client (VM-22, EF-01 ; normes §3 : « parité des clés i18n ») : mêmes clés, même nature de valeur (texte ou
 * liste de même longueur), mêmes variables d'interpolation, aucune valeur vide. fr-CA fait référence ; en-CA le suit.
 */

type Feuilles = ReadonlyMap<string, unknown>;

function feuilles(noeud: unknown, chemin = ""): readonly (readonly [string, unknown])[] {
  if (noeud === null || typeof noeud !== "object" || Array.isArray(noeud)) return [[chemin, noeud]];
  return Object.entries(noeud).flatMap(([cle, valeur]) => feuilles(valeur, chemin === "" ? cle : `${chemin}.${cle}`));
}

const FR: Feuilles = new Map(feuilles(frCA));
const EN: Feuilles = new Map(feuilles(enCA));

function variables(valeur: unknown): string {
  return [...new Set(JSON.stringify(valeur).match(/\{\{\s*[^},\s]+/g) ?? [])].map((variable) => variable.replace(/\{\{\s*/, "")).sort().join(",");
}

function forme(valeur: unknown): string {
  return Array.isArray(valeur) ? `liste de ${String(valeur.length)}` : typeof valeur;
}

function estVide(valeur: unknown): boolean {
  if (typeof valeur === "string") return valeur.trim() === "";
  return !Array.isArray(valeur) || valeur.length === 0 || valeur.some(estVide);
}

function absentesDe(reference: Feuilles, autre: Feuilles): readonly string[] {
  return [...reference.keys()].filter((cle) => !autre.has(cle));
}

function formesDifferentes(): readonly string[] {
  return [...FR].filter(([cle, valeur]) => EN.has(cle) && forme(valeur) !== forme(EN.get(cle)))
    .map(([cle, valeur]) => `${cle} : ${forme(valeur)} / ${forme(EN.get(cle))}`);
}

function variablesDifferentes(): readonly string[] {
  return [...FR].filter(([cle, valeur]) => EN.has(cle) && variables(valeur) !== variables(EN.get(cle)))
    .map(([cle, valeur]) => `${cle} : {${variables(valeur)}} / {${variables(EN.get(cle))}}`);
}

function vides(catalogue: Feuilles): readonly string[] {
  return [...catalogue].filter(([, valeur]) => estVide(valeur)).map(([cle]) => cle);
}

describe("parité des catalogues fr-CA et en-CA (VM-22, EF-01)", () => {
  it.each([["fr-CA", "en-CA", FR, EN], ["en-CA", "fr-CA", EN, FR]])("chaque clé de %s existe en %s", (_de, _vers, reference, autre) => {
    // Arrange (catalogues chargés)

    // Act
    const absentes = absentesDe(reference, autre);

    // Assert
    expect(reference.size).toBeGreaterThan(2500);
    expect(absentes).toEqual([]);
  });

  it("donne à chaque clé la même forme dans les deux langues (texte, ou liste de même longueur)", () => {
    // Arrange (catalogues chargés)

    // Act
    const differentes = formesDifferentes();

    // Assert
    expect(differentes).toEqual([]);
  });

  it("emploie les mêmes variables d'interpolation dans les deux langues", () => {
    // Arrange (catalogues chargés)

    // Act
    const differentes = variablesDifferentes();

    // Assert
    expect(differentes).toEqual([]);
  });

  it.each([["fr-CA", FR], ["en-CA", EN]])("n'a aucune valeur vide en %s", (_langue, catalogue) => {
    // Arrange (catalogues chargés)

    // Act
    const videsTrouvees = vides(catalogue);

    // Assert
    expect(videsTrouvees).toEqual([]);
  });
});

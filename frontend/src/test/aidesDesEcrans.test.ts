import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { matchRoutes } from "react-router";
import { describe, expect, it } from "vitest";
import enCA from "../commun/i18n/ressources/en-CA.json";
import frCA from "../commun/i18n/ressources/fr-CA.json";
import type { CleAidePublique } from "../commun/ui/composant/AidePublique";
import { cleAide } from "../configuration/domaine/regle/aide";
import { routes } from "../app/routes/routes";

interface ContenuAide { readonly titre?: unknown; readonly objet?: unknown; readonly etapes?: unknown; readonly notions?: unknown }
type Aides = Readonly<Record<string, ContenuAide | undefined>>;

/** Clés d'aide de toutes les routes repérées (MT-11, règle 3 : un écran livré sans son aide est incomplet). */
const CLES = [...new Set(routes.flatMap((route) => [route, ...(route.children ?? [])]).map((route) => route.handle as { vue: string; aide?: string } | undefined)
  .filter((handle) => handle !== undefined).map(cleAide))];

/**
 * Écrans publics, hors du gabarit authentifié (pas de repères de route) : leur aide est affichée par AidePublique, preuve dans
 * AidePublique.test.tsx (VM-22).
 */
const AIDES_PUBLIQUES: Readonly<Record<string, CleAidePublique>> = {
  "/connexion": "connexion",
  "/connexion/mot-de-passe-oublie": "motDePasseOublie",
  "/connexion/reinitialisation": "reinitialisationMotDePasse",
};

/** Écrans sans aide, chacun avec son motif (écart nommé dans la fiche VM-22). */
const SANS_AIDE: Readonly<Record<string, string>> = {
  "/vitrine": "page de présentation publique : son contenu décrit la solution, aucune tâche n'y est accomplie",
};

/** Écrans couverts par les essais de bout en bout (e2e/donnees/ecrans.json), lus à l'exécution : l'image du client n'embarque pas e2e/. */
const ECRANS = (JSON.parse(readFileSync(resolve(dirname(fileURLToPath(import.meta.url)), "../../../e2e/donnees/ecrans.json"), "utf8")) as {
  ecrans: readonly { readonly chemin: string }[];
}).ecrans.map((ecran) => ecran.chemin);

/** Rubriques manquantes d'une langue : titre et objet en texte, étapes non vides et notions en liste. */
function manquantes(aides: Aides, cles: readonly string[]): readonly string[] {
  return cles.filter((cle) => {
    const aide = aides[cle];
    return typeof aide?.titre !== "string" || typeof aide.objet !== "string" || !Array.isArray(aide.etapes) || aide.etapes.length === 0
      || !Array.isArray(aide.notions);
  });
}

/** Clé d'aide de l'écran affiché à ce chemin : repères de la route, aide publique, ou « aucune » si l'écran n'en a pas. */
function aideDeLEcran(chemin: string): string {
  const reperes = matchRoutes(routes, chemin)?.at(-1)?.route.handle as { vue: string; aide?: string } | undefined;
  if (reperes !== undefined) return cleAide(reperes);
  return AIDES_PUBLIQUES[chemin] ?? (SANS_AIDE[chemin] === undefined ? `aucune (${chemin})` : "");
}

const AIDES_DES_ECRANS = ECRANS.map(aideDeLEcran).filter((cle) => cle !== "");

describe("aide de chaque écran (MT-11, règle 3)", () => {
  it.each([["fr-CA", frCA.aide], ["en-CA", enCA.aide]])("est rédigée en %s pour toutes les routes", (_langue, aides) => {
    // Arrange (ressources et routes chargées)

    // Act
    const absentes = manquantes(aides, CLES);

    // Assert
    expect(CLES.length).toBeGreaterThan(25);
    expect(absentes).toEqual([]);
  });

  it.each([["fr-CA", frCA.aide], ["en-CA", enCA.aide]])("est rédigée en %s pour chaque écran des essais de bout en bout (VM-22)",
    (_langue, aides) => {
      // Arrange (écrans de e2e/donnees/ecrans.json, routes et ressources chargées)

      // Act
      const absentes = manquantes(aides, AIDES_DES_ECRANS);

      // Assert
      expect(AIDES_DES_ECRANS.length).toBe(ECRANS.length - Object.keys(SANS_AIDE).length);
      expect(absentes).toEqual([]);
    });
});

import { describe, expect, it } from "vitest";
import type { ModeleRapport } from "../modele/Rapport";
import { AUCUN_TYPE, estGlissante, libellesSaisis, parCode, periodeSaisie, typeChoisi } from "./modeles";

const MODELE: ModeleRapport = { id: "m-1", code: "INTERVENTIONS-7J", libelles: { "fr-CA": "Interventions" }, type: "INTERVENTIONS",
  filtres: { types: ["ARRET"] }, regroupement: "", periode: { joursGlissants: 7 }, version: 0 };

describe("rapports préconfigurés (VM-15, EF-05)", () => {
  it("garde l'anglais seulement s'il est renseigné", () => {
    // Act
    const libelles = [libellesSaisis(" Conso ", " "), libellesSaisis("Conso", " Use ")];

    // Assert
    expect(libelles).toEqual([{ "fr-CA": "Conso" }, { "fr-CA": "Conso", "en-CA": "Use" }]);
  });

  it("lit une période glissante si des jours sont donnés, sinon fixe", () => {
    // Act
    const periodes = [periodeSaisie("30", "", ""), periodeSaisie(" ", "2026-01-01", "2026-03-31")];

    // Assert
    expect(periodes).toEqual([{ joursGlissants: 30 }, { du: "2026-01-01", au: "2026-03-31" }]);
    expect(periodes.map(estGlissante)).toEqual([true, false]);
  });

  it.each([["ALERTES", "ALERTES"], ["", "CONSOMMATION"], ["INCONNU", "CONSOMMATION"]])("choisit le type %s ou, à défaut, le premier",
    (choisi, attendu) => {
      // Arrange
      const types = [{ type: "CONSOMMATION", filtres: [], regroupements: [] }, { type: "ALERTES", filtres: [], regroupements: [] }];

      // Act
      const type = typeChoisi(types, choisi);

      // Assert
      expect(type.type).toBe(attendu);
    });

  it("rend aucun type d'un catalogue vide", () => {
    // Act
    const type = typeChoisi([], "ALERTES");

    // Assert
    expect(type).toBe(AUCUN_TYPE);
  });

  it("trie les modèles par code", () => {
    // Act
    const tries = parCode([{ ...MODELE, code: "ZETA" }, { ...MODELE, code: "ALPHA" }]);

    // Assert
    expect(tries.map((modele) => modele.code)).toEqual(["ALPHA", "ZETA"]);
  });
});

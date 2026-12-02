import { describe, expect, it } from "vitest";
import type { TableauRapport } from "../modele/Rapport";
import { BARRES_MAXIMALES, graphiqueDu, proportion } from "./graphique";

const COLONNES = [{ code: "type", nature: "TEXTE" }, { code: "resultat", nature: "TEXTE" }, { code: "nombre", nature: "NOMBRE" }] as const;

describe("graphique d'un rapport (VM-15, EF-07)", () => {
  it("trace la première mesure, libellée par les colonnes texte, les plus grandes d'abord", () => {
    // Arrange
    const tableau: TableauRapport = { type: "INTERVENTIONS", colonnes: COLONNES,
      lignes: [["Arrêt", "Refusée", "1"], ["Désescalade", "Acceptée", "4"], ["Désescalade", "", ""]], syntheses: [] };

    // Act
    const graphique = graphiqueDu(tableau);

    // Assert
    expect(graphique).toEqual({ mesure: "nombre", maximum: 4, barres: [{ libelle: "Désescalade — Acceptée", valeur: 4 },
      { libelle: "Arrêt — Refusée", valeur: 1 }] });
  });

  it("borne le graphique aux plus grandes valeurs", () => {
    // Arrange
    const tableau: TableauRapport = { type: "ALERTES", colonnes: COLONNES,
      lignes: Array.from({ length: 20 }, (_, rang) => ["R", String(rang), String(rang)]), syntheses: [] };

    // Act
    const graphique = graphiqueDu(tableau);

    // Assert
    expect(graphique?.barres).toHaveLength(BARRES_MAXIMALES);
    expect(graphique?.barres[0]).toEqual({ libelle: "R — 19", valeur: 19 });
  });

  it("ne trace rien sans mesure", () => {
    // Act
    const graphique = graphiqueDu({ type: "X", colonnes: [{ code: "type", nature: "TEXTE" }], lignes: [["A"]], syntheses: [] });

    // Assert
    expect(graphique).toBeNull();
  });

  it("ne trace rien quand aucune valeur n'est calculable", () => {
    // Act
    const graphique = graphiqueDu({ type: "X", colonnes: COLONNES, lignes: [["A", "B", ""]], syntheses: [] });

    // Assert
    expect(graphique).toBeNull();
  });

  it.each([[2, 4, 50], [4, 4, 100], [0, 0, 0], [-1, 4, 0]])("rapporte %d sur %d à %d %%", (valeur, maximum, attendu) => {
    // Act
    const longueur = proportion(valeur, maximum);

    // Assert
    expect(longueur).toBe(attendu);
  });
});

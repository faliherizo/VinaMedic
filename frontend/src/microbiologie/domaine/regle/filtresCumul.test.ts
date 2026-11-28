import { describe, expect, it } from "vitest";
import type { FiltresCumul } from "../modele/AntibiogrammeCumule";
import { estSansPeriode, filtresDesParametres, parametresDesFiltres, periodeParDefaut, requeteDesFiltres } from "./filtresCumul";

const AUCUN = { installation: [], unite: [], typeSpecimen: [], organisme: [], antimicrobien: [], classeAtc: [] };
const FILTRES: FiltresCumul = { ...AUCUN, du: "2026-01-01", au: "2026-06-30", organisme: ["o-1", "o-2"], antimicrobien: ["PIP-TAZO"],
  classeAtc: ["J01DH"] };

describe("filtresCumul", () => {
  it("sérialise la période puis chaque valeur de chaque filtre multiple, nom répété (EF-04)", () => {
    // Act
    const parametres = parametresDesFiltres(FILTRES);

    // Assert
    expect(parametres).toEqual([["du", "2026-01-01"], ["au", "2026-06-30"], ["organisme", "o-1"], ["organisme", "o-2"],
      ["antimicrobien", "PIP-TAZO"], ["classeAtc", "J01DH"]]);
  });

  it("encode la chaîne de requête, paramètres préalables en tête", () => {
    // Act
    const requete = requeteDesFiltres({ ...FILTRES, organisme: ["o 1"] }, ["format", "csv"]);

    // Assert
    expect(requete).toBe("format=csv&du=2026-01-01&au=2026-06-30&organisme=o+1&antimicrobien=PIP-TAZO&classeAtc=J01DH");
  });

  it("relit des paramètres d'URL en filtres identiques : l'URL rejoue le même calcul", () => {
    // Arrange
    const url = new URLSearchParams(requeteDesFiltres(FILTRES));

    // Act
    const relus = filtresDesParametres((nom) => url.getAll(nom));

    // Assert
    expect(relus).toEqual(FILTRES);
  });

  it("ignore les valeurs vides et rend une période vide si elle est absente", () => {
    // Arrange
    const url = new URLSearchParams("unite=&unite=u-1&typeSpecimen=s-1&installation=i-1");

    // Act
    const relus = filtresDesParametres((nom) => url.getAll(nom));

    // Assert
    expect(relus).toEqual({ ...AUCUN, du: "", au: "", unite: ["u-1"], typeSpecimen: ["s-1"], installation: ["i-1"] });
    expect(estSansPeriode(relus)).toBe(true);
  });

  it.each([[{ du: "2026-01-01", au: "" }], [{ du: "", au: "2026-01-01" }]])("tient une période entamée pour donnée : %o", (periode) => {
    // Act
    const sansPeriode = estSansPeriode({ ...AUCUN, ...periode });

    // Assert
    expect(sansPeriode).toBe(false);
  });

  it.each([
    [new Date(2026, 10, 27), "2025-11-01", "2026-10-31"],
    [new Date(2026, 0, 15), "2025-01-01", "2025-12-31"],
    [new Date(2024, 2, 1), "2023-03-01", "2024-02-29"],
  ])("propose les douze derniers mois complets au %s", (aujourdhui, du, au) => {
    // Act
    const periode = periodeParDefaut(aujourdhui);

    // Assert
    expect(periode).toEqual({ du, au });
  });
});

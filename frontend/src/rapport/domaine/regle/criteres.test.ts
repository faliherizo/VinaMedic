import { describe, expect, it } from "vitest";
import type { CriteresRapport } from "../modele/Rapport";
import { criteresDepuisUrl, erreursDesCriteres, filtresAdmis, parametresDesCriteres, trenteDerniersJours, valeursSaisies } from "./criteres";

const PAR_DEFAUT = { du: "2026-05-17", au: "2026-06-15" };
const CRITERES: CriteresRapport = { type: "INTERVENTIONS", du: "2026-06-01", au: "2026-06-30", filtres: { types: ["DESESCALADE", "ARRET"] },
  regroupement: "TYPE_RESULTAT" };

describe("critères d'un rapport (VM-15, EF-04)", () => {
  it("propose les 30 derniers jours, aujourd'hui compris", () => {
    // Act
    const periode = trenteDerniersJours(new Date("2026-06-15T12:00:00Z"));

    // Assert
    expect(periode).toEqual(PAR_DEFAUT);
  });

  it("lit plusieurs valeurs séparées par des virgules ou des sauts de ligne, sans blancs ni doublons", () => {
    // Act
    const valeurs = valeursSaisies(" J01D, J01C\nJ01D ,, ");

    // Assert
    expect(valeurs).toEqual(["J01D", "J01C"]);
  });

  it("aller-retour des critères par l'adresse de l'écran", () => {
    // Arrange
    const parametres = new URLSearchParams(parametresDesCriteres(CRITERES) as [string, string][]);

    // Act
    const relus = criteresDepuisUrl(parametres, PAR_DEFAUT);

    // Assert
    expect(relus).toEqual(CRITERES);
    expect(parametres.getAll("f.types")).toEqual(["DESESCALADE", "ARRET"]);
  });

  it("omet le regroupement par défaut de l'adresse et prend la période proposée en son absence", () => {
    // Arrange
    const parametres = new URLSearchParams(parametresDesCriteres({ ...CRITERES, regroupement: "" }) as [string, string][]);
    parametres.delete("du");
    parametres.delete("au");

    // Act
    const relus = criteresDepuisUrl(parametres, PAR_DEFAUT);

    // Assert
    expect(parametres.has("regroupement")).toBe(false);
    expect(relus).toMatchObject({ regroupement: "", du: PAR_DEFAUT.du, au: PAR_DEFAUT.au });
  });

  it("lit une adresse vide comme aucun type choisi", () => {
    // Act
    const relus = criteresDepuisUrl(new URLSearchParams(), PAR_DEFAUT);

    // Assert
    expect(relus).toEqual({ type: "", ...PAR_DEFAUT, filtres: {}, regroupement: "" });
  });

  it("admet des critères complets et une période de 366 jours", () => {
    // Act
    const erreurs = erreursDesCriteres({ ...CRITERES, du: "2026-01-01", au: "2027-01-01" });

    // Assert
    expect(erreurs).toEqual([]);
  });

  it.each([
    ["sans type", { type: "" }, [{ champ: "type", code: "typeRequis" }]],
    ["période inversée", { du: "2026-06-30", au: "2026-06-01" }, [{ champ: "periode", code: "periodeInvalide" }]],
    ["date mal formée", { du: "01/06/2026" }, [{ champ: "periode", code: "periodeInvalide" }]],
    ["fin mal formée", { au: "" }, [{ champ: "periode", code: "periodeInvalide" }]],
    ["période de 367 jours", { du: "2026-01-01", au: "2027-01-02" }, [{ champ: "periode", code: "periodeTropLongue" }]],
    ["201 valeurs", { filtres: { types: Array.from({ length: 201 }, (_, rang) => `T${String(rang)}`) } },
      [{ champ: "filtres", code: "tropDeValeurs" }]],
  ])("refuse avant tout appel : %s", (_cas, ecart, attendues) => {
    // Act
    const erreurs = erreursDesCriteres({ ...CRITERES, ...ecart });

    // Assert
    expect(erreurs).toEqual(attendues);
  });

  it("ne retient que les filtres non vides que le type admet", () => {
    // Act
    const filtres = filtresAdmis({ types: ["ARRET"], regles: ["R1"], unites: [] }, ["types", "unites"]);

    // Assert
    expect(filtres).toEqual({ types: ["ARRET"] });
  });
});

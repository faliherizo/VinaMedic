import { describe, expect, it } from "vitest";
import {
  AUCUN_FILTRE, aujourdhui, estPeriodeInversee, filtresInterventionsDepuisAdresse, jourLisible, libelleValeur,
  parametresDesFiltresInterventions, valeursEnVigueur,
} from "./interventions";

describe("filtres combinés des interventions portés par l'adresse (EF-04, VM-26)", () => {
  it("prend l'usager, chaque filtre à valeurs multiples, la période et la page de l'adresse", () => {
    // Act
    const lus = filtresInterventionsDepuisAdresse(new URLSearchParams(
      "patientId=p-1&type=ARRET&type=DESESCALADE&resultat=REFUSEE&unite=u-1&du=2026-11-01&au=2026-11-30&enAttente=true&page=2"));

    // Assert
    expect(lus).toEqual({ filtres: { patientId: "p-1", types: ["ARRET", "DESESCALADE"], resultats: ["REFUSEE"], unites: ["u-1"],
      du: "2026-11-01", au: "2026-11-30", enAttente: true }, page: 2 });
  });

  it("rend aucun filtre et la première page d'une adresse nue", () => {
    // Act
    const lus = filtresInterventionsDepuisAdresse(new URLSearchParams(""));

    // Assert
    expect(lus).toEqual({ filtres: AUCUN_FILTRE, page: 1 });
  });

  it("écrit seulement les filtres posés, dans des paramètres que l'adresse relit à l'identique", () => {
    // Arrange
    const filtres = { ...AUCUN_FILTRE, types: ["ARRET"], unites: ["u-1", "u-2"], au: "2026-11-30" };

    // Act
    const parametres = parametresDesFiltresInterventions(filtres);

    // Assert
    expect(parametres).toEqual([["type", "ARRET"], ["unite", "u-1"], ["unite", "u-2"], ["au", "2026-11-30"]]);
    expect(filtresInterventionsDepuisAdresse(new URLSearchParams(parametres.map(([nom, valeur]) => [nom, valeur]))).filtres)
      .toEqual(filtres);
  });

  it("ne tient pour inversée qu'une période de deux jours lisibles dont la fin précède le début", () => {
    // Act
    const inversees = [{ du: "2026-11-30", au: "2026-11-01" }, { du: "2026-11-01", au: "2026-11-01" }, { du: "", au: "2026-11-01" },
      { du: "2026-11-30", au: "hier" }].map(estPeriodeInversee);

    // Assert
    expect(inversees).toEqual([true, false, false, false]);
  });
});

describe("règles de l'écran des interventions (VM-12)", () => {

  it("ne propose que les valeurs en vigueur", () => {
    // Arrange
    const valeurs = [{ code: "A", libelles: {}, estEnVigueur: true }, { code: "B", libelles: {}, estEnVigueur: false }];

    // Act
    const proposees = valeursEnVigueur(valeurs);

    // Assert
    expect(proposees.map((valeur) => valeur.code)).toEqual(["A"]);
  });

  it("traduit une valeur, sinon garde son code", () => {
    // Arrange
    const valeur = { code: "ARRET", libelles: { "fr-CA": "Arrêt", "en-CA": "Stop" } };

    // Act
    const libelles = [libelleValeur(valeur, "en-CA"), libelleValeur({ code: "X", libelles: {} }, "fr-CA")];

    // Assert
    expect(libelles).toEqual(["Stop", "X"]);
  });

  it("date le jour du poste au format ISO et l'écrit en toutes lettres", () => {
    // Arrange
    const instant = new Date(2026, 10, 28, 23, 30);

    // Act
    const jour = aujourdhui(instant);

    // Assert
    expect(jour).toBe("2026-11-28");
    expect(jourLisible(jour, "fr-CA")).toBe("28 novembre 2026");
  });
});

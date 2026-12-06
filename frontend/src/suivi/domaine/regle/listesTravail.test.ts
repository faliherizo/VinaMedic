import { describe, expect, it } from "vitest";
import type { ListeTravail } from "../modele/ListesTravail";
import { cibleDeLaPortee, CRITERES_PAR_DEFAUT, requeteUsagers, sensAnnonce, trierPar } from "./listesTravail";

const UNITE: ListeTravail = { id: "l-1", nom: "Médecine", nature: "UNITE", uniteId: "u-1", specialiteCode: null, version: 0 };
const NOMS = new Map([["u-1", "Médecine 4e est"]]);

describe("règles des listes de travail", () => {
  it("trie d'abord en ordre croissant un autre champ, puis inverse l'ordre du champ déjà trié", () => {
    // Arrange
    const parAge = trierPar(CRITERES_PAR_DEFAUT, "AGE");

    // Act
    const inverse = trierPar(parAge, "AGE");

    // Assert
    expect(parAge).toEqual({ tri: "AGE", ordre: "asc", enAlerte: false, motif: "" });
    expect(inverse.ordre).toBe("desc");
    expect(trierPar(inverse, "AGE").ordre).toBe("asc");
  });

  it("annonce le sens du seul en-tête trié", () => {
    // Arrange
    const descendant = { ...CRITERES_PAR_DEFAUT, ordre: "desc" as const };

    // Act
    const sens = sensAnnonce(descendant, "PRIORITE");

    // Assert
    expect(sens).toBe("descending");
    expect(sensAnnonce(CRITERES_PAR_DEFAUT, "PRIORITE")).toBe("ascending");
    expect(sensAnnonce(CRITERES_PAR_DEFAUT, "AGE")).toBeUndefined();
  });

  it("nomme la cible de chaque portée", () => {
    // Act
    const unite = cibleDeLaPortee(UNITE, NOMS);

    // Assert
    expect(unite).toBe("Médecine 4e est");
    expect(cibleDeLaPortee({ ...UNITE, uniteId: "u-9" }, NOMS)).toBe("u-9");
    expect(cibleDeLaPortee({ ...UNITE, uniteId: null }, NOMS)).toBe("");
    expect(cibleDeLaPortee({ ...UNITE, nature: "SPECIALITE", specialiteCode: "MED" }, NOMS)).toBe("MED");
    expect(cibleDeLaPortee({ ...UNITE, nature: "SPECIALITE" }, NOMS)).toBe("");
    expect(cibleDeLaPortee({ ...UNITE, nature: "PERSONNELLE" }, NOMS)).toBe("");
  });

  it("compose la requête des usagers, les filtres « en alerte » et motif seulement s'ils sont demandés", () => {
    // Act
    const requete = requeteUsagers({ tri: "DUREE", ordre: "desc", enAlerte: true, motif: "PNEU" }, 2, 10);

    // Assert
    expect(requete).toBe("tri=DUREE&ordre=desc&enAlerte=true&motif=PNEU&page=2&taille=10");
    expect(requeteUsagers(CRITERES_PAR_DEFAUT, 1, 10)).toBe("tri=PRIORITE&ordre=asc&page=1&taille=10");
  });
});

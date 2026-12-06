import { describe, expect, it } from "vitest";
import type { ListeTravail } from "../modele/ListesTravail";
import {
  adresseDeLEtat, cibleDeLaPortee, CRITERES_PAR_DEFAUT, etatDepuisAdresse, requeteExport, requeteUsagers, sensAnnonce, trierPar,
} from "./listesTravail";

const UNITE: ListeTravail = { id: "l-1", nom: "Médecine", nature: "UNITE", uniteId: "u-1", specialiteCode: null, version: 0 };
const NOMS = new Map([["u-1", "Médecine 4e est"]]);

describe("règles des listes de travail", () => {
  it("trie d'abord en ordre croissant un autre champ, puis inverse l'ordre du champ déjà trié", () => {
    // Arrange
    const parAge = trierPar(CRITERES_PAR_DEFAUT, "AGE");

    // Act
    const inverse = trierPar(parAge, "AGE");

    // Assert
    expect(parAge).toEqual({ ...CRITERES_PAR_DEFAUT, tri: "AGE", ordre: "asc" });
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

  it("compose la requête des usagers, chaque filtre seulement s'il est demandé, une valeur par paramètre répété", () => {
    // Act
    const requete = requeteUsagers({ tri: "DUREE", ordre: "desc", enAlerte: true, medecins: ["MD-1", "MD-2"], motifs: ["PNEU"],
      specialites: ["MED"] }, 2, 10);

    // Assert
    expect(requete).toBe("tri=DUREE&ordre=desc&enAlerte=true&medecin=MD-1&medecin=MD-2&motif=PNEU&specialite=MED&page=2&taille=10");
    expect(requeteUsagers(CRITERES_PAR_DEFAUT, 1, 10)).toBe("tri=PRIORITE&ordre=asc&page=1&taille=10");
    expect(requeteExport({ ...CRITERES_PAR_DEFAUT, motifs: ["PNEU"] }, "xlsx")).toBe("format=xlsx&tri=PRIORITE&ordre=asc&motif=PNEU");
  });

  it("relit de l'adresse la liste, le tri, les filtres et la page ; un tri ou un ordre inconnu vaut celui par défaut", () => {
    // Arrange
    const adresse = new URLSearchParams("liste=l-1&tri=AGE&ordre=desc&enAlerte=true&medecin=MD-1&medecin=MD-2&motif=PNEU"
      + "&specialite=MED&page=3");

    // Act
    const etat = etatDepuisAdresse(adresse);

    // Assert
    expect(etat).toEqual({ liste: "l-1", page: 3, criteres: { tri: "AGE", ordre: "desc", enAlerte: true, medecins: ["MD-1", "MD-2"],
      motifs: ["PNEU"], specialites: ["MED"] } });
    expect(etatDepuisAdresse(new URLSearchParams("tri=NOM&ordre=autre"))).toEqual({ liste: null, page: 1,
      criteres: CRITERES_PAR_DEFAUT });
  });

  it("écrit l'adresse sans le tri par défaut ni la première page, de sorte qu'une relecture rende le même état", () => {
    // Arrange
    const criteres = { ...CRITERES_PAR_DEFAUT, tri: "MOTIF" as const, enAlerte: true, specialites: ["MED"] };

    // Act
    const adresse = adresseDeLEtat("l-1", criteres, 2);

    // Assert
    expect(adresse).toBe("liste=l-1&tri=MOTIF&ordre=asc&enAlerte=true&specialite=MED&page=2");
    expect(etatDepuisAdresse(new URLSearchParams(adresse))).toEqual({ liste: "l-1", criteres, page: 2 });
    expect(adresseDeLEtat("l-1", CRITERES_PAR_DEFAUT, 1)).toBe("liste=l-1");
    expect(adresseDeLEtat(null, { ...CRITERES_PAR_DEFAUT, ordre: "desc" }, 1)).toBe("tri=PRIORITE&ordre=desc");
  });
});

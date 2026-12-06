import { describe, expect, it } from "vitest";
import {
  enRequete, estCochee, pageDeLAdresse, repetes, siCochee, siPageSuivante, siPresent, texteDeLAdresse, valeursRepetees,
} from "./parametresUrl";

describe("filtres portés par l'adresse (VM-26)", () => {
  it("lit les valeurs répétées sans espaces, sans vide ni doublon, dans l'ordre de l'adresse", () => {
    // Act
    const valeurs = valeursRepetees(new URLSearchParams("etat=VUE&etat=%20NOUVELLE%20&etat=&etat=VUE"), "etat");

    // Assert
    expect(valeurs).toEqual(["VUE", "NOUVELLE"]);
  });

  it("ramène une page absente, nulle, négative ou non entière à la première", () => {
    // Act
    const pages = ["", "page=3", "page=0", "page=-2", "page=1.5", "page=x"].map((requete) => pageDeLAdresse(new URLSearchParams(requete)));

    // Assert
    expect(pages).toEqual([1, 3, 1, 1, 1, 1]);
  });

  it("ne tient une case pour cochée que si l'adresse porte « true »", () => {
    // Act
    const cases = ["enAttente=true", "enAttente=1", ""].map((requete) => estCochee(new URLSearchParams(requete), "enAttente"));

    // Assert
    expect(cases).toEqual([true, false, false]);
  });

  it("lit un texte unique sans espaces, vide s'il est absent", () => {
    // Act
    const textes = [texteDeLAdresse(new URLSearchParams("du=%202026-11-01%20"), "du"), texteDeLAdresse(new URLSearchParams(""), "du")];

    // Assert
    expect(textes).toEqual(["2026-11-01", ""]);
  });

  it("n'écrit dans l'adresse que les filtres posés et la page au-delà de la première", () => {
    // Act
    const requete = enRequete([...repetes("unite", ["u 1", "u-2"]), ...siPresent("du", ""), ...siPresent("au", "2026-11-30"),
      ...siCochee("enAttente", false), ...siCochee("enAlerte", true), ...siPageSuivante(1), ...siPageSuivante(4)]);

    // Assert
    expect(requete).toBe("unite=u+1&unite=u-2&au=2026-11-30&enAlerte=true&page=4");
  });
});

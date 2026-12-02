import { describe, expect, it } from "vitest";
import type { RepriseSaisie } from "../../domaine/modele/Reprise";
import { suffixeReprise, versDemandeReprise, versPageReprises, versReprise } from "./mappeurReprise";

const DDD = { voie: "IV", quantite: 14, unite: "G", effetDu: "2030-01-01" };
const MOTIF = "Saisie erronée de la pharmacienne";

function saisie(proposee: RepriseSaisie["proposee"], quantite = ""): RepriseSaisie {
  return { proposee, motif: MOTIF, quantite, unite: "MG" };
}

describe("mappeur des reprises (VM-01-R)", () => {
  it.each([
    ["ANNULATION_DDD", "ddd/annulation"],
    ["CORRECTION_DDD", "ddd/correction"],
  ] as const)("adresse la reprise %s à %s", (nature, suffixe) => {
    // Act
    const chemin = suffixeReprise(saisie({ nature, ddd: DDD }));

    // Assert
    expect(chemin).toBe(suffixe);
  });

  it("adresse l'annulation du retrait à la surveillance", () => {
    // Act
    const chemin = suffixeReprise(saisie({ nature: "ANNULATION_RETRAIT", fin: "2027-01-01" }));

    // Assert
    expect(chemin).toBe("surveillance/retrait/annulation");
  });

  it("n'envoie que le motif d'une annulation de retrait", () => {
    // Act
    const demande = versDemandeReprise(saisie({ nature: "ANNULATION_RETRAIT", fin: "2027-01-01" }));

    // Assert
    expect(demande).toEqual({ motif: MOTIF });
  });

  it("désigne la DDD annulée par sa voie et sa date d'effet", () => {
    // Act
    const demande = versDemandeReprise(saisie({ nature: "ANNULATION_DDD", ddd: DDD }));

    // Assert
    expect(demande).toEqual({ voie: "IV", effetDu: "2030-01-01", motif: MOTIF });
  });

  it("envoie la quantité corrigée à virgule décimale comme un nombre, avec l'unité choisie", () => {
    // Act
    const demande = versDemandeReprise(saisie({ nature: "CORRECTION_DDD", ddd: DDD }, "1,4"));

    // Assert
    expect(demande).toEqual({ voie: "IV", effetDu: "2030-01-01", motif: MOTIF, unite: "MG", quantite: 1.4 });
  });

  it("n'envoie pas une quantité corrigée vide : le serveur nomme le champ", () => {
    // Act
    const demande = versDemandeReprise(saisie({ nature: "CORRECTION_DDD", ddd: DDD }));

    // Assert
    expect(demande).toEqual({ voie: "IV", effetDu: "2030-01-01", motif: MOTIF, unite: "MG" });
  });

  it("traduit les champs absents d'une entrée du journal par null", () => {
    // Act
    const reprise = versReprise({ nature: "ANNULATION_RETRAIT", date: "2026-01-01", motif: MOTIF, le: "2026-12-02T15:00:00Z" });

    // Assert
    expect(reprise).toEqual({ nature: "ANNULATION_RETRAIT", voie: null, date: "2026-01-01", avant: null, apres: null, finAvant: null,
      motif: MOTIF, auteur: null, le: "2026-12-02T15:00:00Z" });
  });

  it("lit une page du journal", () => {
    // Act
    const page = versPageReprises({ elements: [{ nature: "CORRECTION_DDD", voie: "IV", date: "2019-01-01", avant: DDD,
      apres: { ...DDD, quantite: 1.4 }, finAvant: null, motif: MOTIF, auteur: "Pharm. Rose Tremblay", le: "2026-12-02T15:00:00Z" }],
    page: 2, totalPages: 3 });

    // Assert
    expect(page.page).toBe(2);
    expect(page.totalPages).toBe(3);
    expect(page.elements[0]?.apres?.quantite).toBe(1.4);
    expect(page.elements[0]?.auteur).toBe("Pharm. Rose Tremblay");
  });
});

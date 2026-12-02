import { describe, expect, it } from "vitest";
import type { Antimicrobien } from "../modele/Antimicrobien";
import { cleReprise, estEnVigueurOuPassee, reprisesPossibles } from "./reprise";

const IV_2019 = { voie: "IV", quantite: 14, unite: "G", effetDu: "2019-01-01" };
const IV_2030 = { voie: "IV", quantite: 12.5, unite: "G", effetDu: "2030-01-01" };
const PO_2030 = { voie: "PO", quantite: 2, unite: "G", effetDu: "2030-01-01" };
const BASE: Antimicrobien = {
  id: "a-pip", code: "PIP-TAZO", libelles: { "fr-CA": "Pipéracilline-tazobactam" }, abreviation: "P/T", codeAtc: "J01CR05",
  classeAtc: "J01CR", estSousSurveillance: false, dddEnVigueur: [IV_2019], historiqueDdd: [IV_2019, IV_2030, PO_2030],
  surveillances: [], version: 3,
};

describe("reprises proposées d'un antimicrobien (ADR 0057)", () => {
  it("tient pour entrée en vigueur une DDD datée au plus tard de la DDD en vigueur de sa voie", () => {
    // Act
    const enVigueur = estEnVigueurOuPassee(BASE, IV_2019);

    // Assert
    expect(enVigueur).toBe(true);
  });

  it("tient pour à venir une DDD plus récente que la DDD en vigueur de sa voie", () => {
    // Act
    const enVigueur = estEnVigueurOuPassee(BASE, IV_2030);

    // Assert
    expect(enVigueur).toBe(false);
  });

  it("tient pour à venir la DDD d'une voie qui n'en a encore aucune en vigueur", () => {
    // Act
    const enVigueur = estEnVigueurOuPassee(BASE, PO_2030);

    // Assert
    expect(enVigueur).toBe(false);
  });

  it("propose de corriger la DDD en vigueur et d'annuler les DDD à venir", () => {
    // Act
    const proposees = reprisesPossibles(BASE);

    // Assert
    expect(proposees).toEqual([{ nature: "CORRECTION_DDD", ddd: IV_2019 }, { nature: "ANNULATION_DDD", ddd: IV_2030 },
      { nature: "ANNULATION_DDD", ddd: PO_2030 }]);
  });

  it("propose d'annuler le retrait programmé d'une molécule encore surveillée", () => {
    // Arrange
    const programme = { ...BASE, historiqueDdd: [], estSousSurveillance: true,
      surveillances: [{ debut: "2026-01-01", fin: "2027-06-01" }] };

    // Act
    const proposees = reprisesPossibles(programme);

    // Assert
    expect(proposees).toEqual([{ nature: "ANNULATION_RETRAIT", fin: "2027-06-01" }]);
  });

  it("ne propose pas d'annuler un retrait déjà effectif", () => {
    // Arrange
    const retiree = { ...BASE, historiqueDdd: [], surveillances: [{ debut: "2024-01-01", fin: "2025-01-01" }] };

    // Act
    const proposees = reprisesPossibles(retiree);

    // Assert
    expect(proposees).toEqual([]);
  });

  it("ne propose rien pour une période en cours sans retrait", () => {
    // Arrange
    const enCours = { ...BASE, historiqueDdd: [], estSousSurveillance: true, surveillances: [{ debut: "2026-01-01", fin: null }] };

    // Act
    const proposees = reprisesPossibles(enCours);

    // Assert
    expect(proposees).toEqual([]);
  });

  it("donne une clé distincte à chaque proposition", () => {
    // Act
    const cles = [...reprisesPossibles(BASE), { nature: "ANNULATION_RETRAIT", fin: "2027-06-01" } as const].map(cleReprise);

    // Assert
    expect(cles).toEqual(["CORRECTION_DDD-IV-2019-01-01", "ANNULATION_DDD-IV-2030-01-01", "ANNULATION_DDD-PO-2030-01-01",
      "ANNULATION_RETRAIT-2027-06-01"]);
  });
});

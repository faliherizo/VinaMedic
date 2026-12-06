import { describe, expect, it } from "vitest";
import type { AntibiotiquesInfectionDto, ConsommationDto, DimensionsConsommationDto } from "../dto/ConsommationDto";
import { versAntibiotiquesInfection, versConsommation, versDimensions } from "./mappeurConsommation";

const INDICATEURS = { ddd: "3.69", dot: 6, lot: 6, dddPour1000: "410.05", dotPour1000: 666.67, lotPour1000: "666.67", administrations: 7,
  administrationsSansDdd: 0 };

const CONSOMMATION: ConsommationDto = {
  du: "2026-07-01", au: "2026-07-10", regrouperPar: ["UNITE", "MOLECULE", "CLASSE_ATC", "VOIE"], joursPresence: 22,
  total: { ddd: 9.1, dot: 13, lot: 12, administrations: 17, administrationsSansDdd: 2 },
  lignes: { page: 1, taille: 10, total: 2, totalPages: 1, elements: [
    { installation: { id: "h1", code: "H1", nom: "Hôpital 1" }, unite: { id: "u-a" }, molecule: { code: "AMOX" }, classeAtc: "J01CA04",
      voie: "PO", medecin: { identifiant: "1234567", nom: "Tremblay, Anne" }, joursPresence: 9, indicateurs: INDICATEURS },
    { installation: null, medecin: { identifiant: "7654321" }, joursPresence: 0, indicateurs: { ...INDICATEURS, dddPour1000: null } },
  ] },
  nonCalculables: [{ motif: "DDD_ABSENTE", administrations: 1, molecules: ["FOSFO"] }],
};

describe("mappeurConsommation", () => {
  it("convertit les décimaux reçus en nombres, absents en nuls (indicateur non calculable, jamais zéro)", () => {
    // Act
    const consommation = versConsommation(CONSOMMATION);

    // Assert
    expect(consommation.total).toEqual({ ddd: 9.1, dot: 13, lot: 12, dddPour1000: null, dotPour1000: null, lotPour1000: null,
      administrations: 17, administrationsSansDdd: 2 });
    expect(consommation.lignes).toMatchObject({ page: 1, totalPages: 1, total: 2 });
    expect(consommation.nonCalculables).toEqual([{ motif: "DDD_ABSENTE", administrations: 1, molecules: ["FOSFO"] }]);
  });

  it("rend nulles les dimensions absentes du JSON, lieux et molécule complétés", () => {
    // Act
    const [complete, partielle] = versConsommation(CONSOMMATION).lignes.elements;

    // Assert
    expect(complete).toEqual({ installation: { id: "h1", code: "H1", nom: "Hôpital 1" }, unite: { id: "u-a", code: null, nom: null },
      molecule: { code: "AMOX", abreviation: null, libelles: {}, classeAtc: null }, classeAtc: "J01CA04", voie: "PO",
      medecin: { identifiant: "1234567", nom: "Tremblay, Anne" }, joursPresence: 9, indicateurs: { ddd: 3.69, dot: 6, lot: 6, dddPour1000: 410.05, dotPour1000: 666.67, lotPour1000: 666.67, administrations: 7,
        administrationsSansDdd: 0 } });
    expect(partielle).toMatchObject({ installation: null, unite: null, molecule: null, classeAtc: null, voie: null,
      medecin: { identifiant: "7654321", nom: null }, indicateurs: { dddPour1000: null } });
  });

  it("convertit les dimensions proposées aux filtres", () => {
    // Arrange
    const dto: DimensionsConsommationDto = { installations: [{ id: "h1", code: "H1", nom: "Hôpital 1", unites: [{ id: "u-a", code: "A", nom: "A" }] }],
      molecules: [{ code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam" }, classeAtc: "J01CR05" }],
      classesAtc: ["J01CR05"], voies: ["IV"] };

    // Act
    const dimensions = versDimensions(dto);

    // Assert
    expect(dimensions).toEqual(dto);
  });

  it("convertit les fenêtres de l'usager, DDD absente rendue nulle", () => {
    // Arrange
    const fenetre = { du: "2026-07-06", au: "2026-07-08", lot: 3, molecules: [{ molecule: { code: "FOSFO", abreviation: "FOS" }, jours: 1,
      administrations: 1, administrationsSansDdd: 1, premierJour: "2026-07-07", dernierJour: "2026-07-07", voies: ["IV"] },
    { molecule: { code: "AMOX" }, jours: 2, administrations: 2, ddd: "1.6666666667", administrationsSansDdd: 0, premierJour: "2026-07-06",
      dernierJour: "2026-07-07", voies: ["PO"] }] };
    const dto: AntibiotiquesInfectionDto = { episodeLe: "2026-07-06", joursAvant: 5, joursPendant: 3,
      avant: { du: "2026-07-01", au: "2026-07-05", lot: 0, molecules: [] }, pendant: fenetre };

    // Act
    const antibiotiques = versAntibiotiquesInfection(dto);

    // Assert
    expect(antibiotiques.avant).toEqual({ du: "2026-07-01", au: "2026-07-05", lot: 0, molecules: [] });
    expect(antibiotiques.pendant.molecules.map((ligne) => ligne.ddd)).toEqual([null, 1.6666666667]);
    expect(antibiotiques.pendant.molecules[0]?.molecule).toEqual({ code: "FOSFO", abreviation: "FOS", libelles: {}, classeAtc: null });
    expect(antibiotiques).toMatchObject({ episodeLe: "2026-07-06", joursAvant: 5, joursPendant: 3 });
  });
});

import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FiltresConsommation } from "../consommation/domaine/modele/Consommation";
import { ConsommationMemoire } from "./ConsommationMemoire";
import { DIMENSIONS, INFECTION_P2, PAR_UNITE } from "./donneesConsommation";

const FILTRES: FiltresConsommation = { du: "2026-07-01", au: "2026-07-10", installations: [], unites: [], molecules: [], classesAtc: [],
  voies: [], medecins: [], regrouperPar: ["UNITE"], page: 1 };

const ONZE_LIGNES = { ...PAR_UNITE, lignes: Array.from({ length: 11 }, () => PAR_UNITE.lignes[0]).filter((ligne) => ligne !== undefined) };

/** La doublure répond comme l'API aux cas que les écrans n'atteignent pas. */
describe("ConsommationMemoire", () => {
  it("sert la population configurée pour la période et les axes demandés, lignes en pages de dix", async () => {
    // Arrange
    const consommation = new ConsommationMemoire(ONZE_LIGNES);

    // Act
    const page = await consommation.calculer({ ...FILTRES, page: 2 });

    // Assert
    expect(page).toMatchObject({ du: "2026-07-01", au: "2026-07-10", regrouperPar: ["UNITE"], joursPresence: 22,
      lignes: { page: 2, totalPages: 2, total: 11 } });
    expect(page.lignes.elements).toHaveLength(1);
    expect(consommation.calculs).toEqual([{ ...FILTRES, page: 2 }]);
  });

  it("ne sert aucune consommation par défaut", async () => {
    // Arrange
    const consommation = new ConsommationMemoire();

    // Act
    const resultat = await consommation.calculer(FILTRES);

    // Assert
    expect(resultat).toMatchObject({ joursPresence: 0, nonCalculables: [], lignes: { elements: [], total: 0 } });
  });

  it("refuse des filtres invalides en nommant le filtre", async () => {
    // Arrange
    const consommation = new ConsommationMemoire();

    // Act & Assert
    await expect(consommation.calculer({ ...FILTRES, au: "2026-06-01" })).rejects.toMatchObject({ statut: 400, erreurs: [{ champ: "au" }] });
  });

  it("sert les dimensions configurées, aucune par défaut", async () => {
    // Arrange
    const avec = new ConsommationMemoire(undefined, DIMENSIONS);

    // Act
    const dimensions = await Promise.all([avec.lireDimensions(), new ConsommationMemoire().lireDimensions()]);

    // Assert
    expect(dimensions).toEqual([DIMENSIONS, { installations: [], molecules: [], classesAtc: [], voies: [] }]);
  });

  it("sert les antibiotiques configurés de l'usager", async () => {
    // Arrange
    const consommation = new ConsommationMemoire(undefined, undefined, { "p-2": INFECTION_P2 });

    // Act
    const antibiotiques = await consommation.lireAntibiotiquesInfection("p-2", { episodeLe: "2026-07-06", joursAvant: 5, joursPendant: 3 });

    // Assert
    expect(antibiotiques).toBe(INFECTION_P2);
  });

  it("borne les deux fenêtres vides d'un usager sans antibiotique comme l'API", async () => {
    // Arrange
    const consommation = new ConsommationMemoire();

    // Act
    const antibiotiques = await consommation.lireAntibiotiquesInfection("p-1", { episodeLe: "2026-03-01", joursAvant: 30, joursPendant: 14 });

    // Assert
    expect(antibiotiques).toEqual({ episodeLe: "2026-03-01", joursAvant: 30, joursPendant: 14,
      avant: { du: "2026-01-30", au: "2026-02-28", lot: 0, molecules: [] }, pendant: { du: "2026-03-01", au: "2026-03-14", lot: 0, molecules: [] } });
  });

  it.each([
    ["joursAvant", { joursAvant: 0, joursPendant: 14 }], ["joursAvant", { joursAvant: 366, joursPendant: 14 }],
    ["joursPendant", { joursAvant: 30, joursPendant: 0 }], ["joursPendant", { joursAvant: 30, joursPendant: 366 }],
  ])("refuse une fenêtre hors bornes en nommant %s", async (champ, jours) => {
    // Arrange
    const consommation = new ConsommationMemoire();

    // Act & Assert
    await expect(consommation.lireAntibiotiquesInfection("p-1", { episodeLe: "2026-03-01", ...jours }))
      .rejects.toMatchObject({ statut: 400, erreurs: [{ champ }] });
  });

  it("tient pour introuvable un usager déclaré inconnu", async () => {
    // Arrange
    const consommation = new ConsommationMemoire();
    consommation.patientsInconnus.add("p-9");

    // Act & Assert
    await expect(consommation.lireAntibiotiquesInfection("p-9", { episodeLe: "2026-03-01", joursAvant: 30, joursPendant: 14 }))
      .rejects.toEqual(new ErreurApi(404, "consommation.patient.introuvable"));
  });
});

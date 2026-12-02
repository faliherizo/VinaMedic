import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PharmacieGatewayHttp } from "./PharmacieGatewayHttp";

const ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
const PARAMETRES = "/api/v1/pharmacie/parametres";
const DESIGNATIONS = "/api/v1/referentiels/designations";
const VOIE = { code: "IV", libelles: { "fr-CA": "Intraveineuse" } };
const ADMINISTRATION = {
  id: "ad-1", antimicrobienId: "a-1", antimicrobienCode: "PIP-TAZO", abreviation: "P/T", libelles: { "fr-CA": "Pipéracilline-tazobactam" },
  quantite: 4.5, unite: "G", voie: "IV", administreeLe: "2026-11-27T08:00:00", jour: "2026-11-27", frequence: "Q8H",
  ordonnanceSource: "ORD-77", identifiantSource: "EXE-77-1", sejourId: null, etat: "REMPLACEE", recueLe: "2026-11-27T15:15:00Z",
} as const;
const DTO = {
  id: "a-1", code: "PIP-TAZO", libelles: { "fr-CA": "Pipéracilline-tazobactam" }, abreviation: "PIP-TAZO", codeAtc: "J01CR05",
  classeAtc: "J01CR", estSousSurveillance: true, dddEnVigueur: [{ voie: "IV", quantite: 14, unite: "g", effetDu: "2019-01-01" }],
  historiqueDdd: [{ voie: "IV", quantite: 14, unite: "g", effetDu: "2019-01-01" }],
  surveillances: [{ debut: "2024-01-01", fin: "2025-01-01" }, { debut: "2026-01-01" }], version: 3,
};

function gateway() {
  const http = new ClientHttpFactice({
    [`${ANTIMICROBIENS}?page=2&taille=10`]: () => ({ elements: [DTO], page: 2, taille: 10, total: 11, totalPages: 2 }),
    [ANTIMICROBIENS]: () => ({ id: "a-2" }),
    [`PUT ${ANTIMICROBIENS}/a-1`]: () => undefined,
    [`${ANTIMICROBIENS}/a-1`]: () => DTO,
    [`${ANTIMICROBIENS}/a-1/ddd`]: () => undefined,
    [`${ANTIMICROBIENS}/a-1/surveillance`]: () => undefined,
    [`${ANTIMICROBIENS}/a-1/surveillance/retrait`]: () => undefined,
    [PARAMETRES]: () => ({ catalogueVoiesId: "k-voies", catalogues: [], voies: [VOIE], unites: [], version: 2 }),
    [`PUT ${PARAMETRES}`]: () => undefined,
    [DESIGNATIONS]: () => undefined,
    [`${ANTIMICROBIENS}/a-1/ddd/correction`]: () => undefined,
    [`${ANTIMICROBIENS}/a-1/reprises?page=1&taille=10`]: () => ({ elements: [{ nature: "ANNULATION_DDD", voie: "IV",
      date: "2030-01-01", avant: { voie: "IV", quantite: 14, unite: "G", effetDu: "2030-01-01" }, motif: "Saisie erronée de la DDD",
      auteur: "Pharm. Rose Tremblay", le: "2026-12-02T15:00:00Z" }], page: 1, taille: 10, total: 1, totalPages: 1 }),
    ["/api/v1/patients/p%2F1/administrations?page=2&taille=10"]: () => ({ elements: [ADMINISTRATION], page: 2, taille: 10, total: 21,
      totalPages: 3 }),
  });
  return { http, pharmacie: new PharmacieGatewayHttp(http) };
}

describe("PharmacieGatewayHttp", () => {
  it("lit une page en traduisant une période en cours par une fin nulle", async () => {
    // Arrange
    const { pharmacie } = gateway();

    // Act
    const page = await pharmacie.listerAntimicrobiens(2);

    // Assert
    expect(page.page).toBe(2);
    expect(page.totalPages).toBe(2);
    expect(page.elements[0]?.surveillances).toEqual([{ debut: "2024-01-01", fin: "2025-01-01" }, { debut: "2026-01-01", fin: null }]);
    expect(page.elements[0]?.dddEnVigueur).toEqual(DTO.dddEnVigueur);
  });

  it("crée un antimicrobien sans libellé anglais vide", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    const id = await pharmacie.creerAntimicrobien({ code: "VANCO", libelleFrancais: "Vancomycine", libelleAnglais: " ",
      abreviation: "VAN", codeAtc: "J01XA01" });

    // Assert
    expect(id).toBe("a-2");
    expect(http.appels.at(-1)).toEqual({ chemin: ANTIMICROBIENS, corps: { code: "VANCO", libelles: { "fr-CA": "Vancomycine" },
      abreviation: "VAN", codeAtc: "J01XA01" } });
  });

  it("remplace la description avec les deux libellés sur la version lue", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.modifierAntimicrobien("a-1", { libelleFrancais: "Vancomycine", libelleAnglais: "Vancomycin",
      abreviation: "VAN", codeAtc: "J01XA01" }, 3);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${ANTIMICROBIENS}/a-1`, corps: {
      libelles: { "fr-CA": "Vancomycine", "en-CA": "Vancomycin" }, abreviation: "VAN", codeAtc: "J01XA01" }, version: 3 });
  });

  it("lit un antimicrobien et sa version", async () => {
    // Arrange
    const { pharmacie } = gateway();

    // Act
    const antimicrobien = await pharmacie.lireAntimicrobien("a-1");

    // Assert
    expect(antimicrobien.version).toBe(3);
    expect(antimicrobien.surveillances.at(-1)).toEqual({ debut: "2026-01-01", fin: null });
  });

  it("envoie une DDD à virgule décimale comme un nombre", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.definirDdd("a-1", { voie: "IV", quantite: "12,5", unite: "G", effetDu: "2026-01-01" });

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ voie: "IV", quantite: 12.5, unite: "G", effetDu: "2026-01-01" });
  });

  it("n'envoie ni quantité ni date absentes", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.definirDdd("a-1", { voie: "IV", quantite: "", unite: "G", effetDu: "" });

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ voie: "IV", unite: "G" });
  });

  it.each([["placement", "surveillance"], ["retrait", "surveillance/retrait"]] as const)(
    "envoie le changement « %s » à sa route", async (changement, suite) => {
      // Arrange
      const { http, pharmacie } = gateway();

      // Act
      await pharmacie.changerSurveillance("a-1", changement, "2026-01-01");

      // Assert
      expect(http.appels.at(-1)).toEqual({ chemin: `${ANTIMICROBIENS}/a-1/${suite}`, corps: { effetDu: "2026-01-01" } });
    });

  it("lit les paramètres en traduisant les catalogues absents en null", async () => {
    // Arrange
    const { pharmacie } = gateway();

    // Act
    const parametres = await pharmacie.lireParametres();

    // Assert
    expect(parametres).toEqual({ catalogueVoiesId: "k-voies", catalogueUnitesId: null, catalogueMedicamentsId: null, catalogues: [],
      voies: [VOIE], unites: [], version: 2 });
  });

  it("désigne le catalogue des médicaments au référentiel, pour le rôle pharmacie.medicament (VM-04)", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.designerCatalogueMedicaments("k-medicaments");

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: DESIGNATIONS, corps: { role: "pharmacie.medicament", catalogueId: "k-medicaments" } });
  });

  it("retire la désignation du catalogue des médicaments sans catalogue dans le corps (VM-04)", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.designerCatalogueMedicaments(null);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: DESIGNATIONS, corps: { role: "pharmacie.medicament" } });
  });

  it("lit une page des administrations de l'usager (VM-04)", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    const page = await pharmacie.listerAdministrations("p/1", 2);

    // Assert
    expect(http.appels.at(-1)?.chemin).toBe("/api/v1/patients/p%2F1/administrations?page=2&taille=10");
    expect(page).toEqual({ page: 2, totalPages: 3, elements: [{ id: "ad-1", antimicrobienCode: "PIP-TAZO", abreviation: "P/T",
      libelles: { "fr-CA": "Pipéracilline-tazobactam" }, quantite: 4.5, unite: "G", voie: "IV", administreeLe: "2026-11-27T08:00:00",
      jour: "2026-11-27", frequence: "Q8H", etat: "REMPLACEE" }] });
  });

  it("désigne en omettant les catalogues non désignés", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.designerParametres({ catalogueVoiesId: null, catalogueUnitesId: "k-unites" }, 2);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${PARAMETRES}`, corps: { catalogueUnitesId: "k-unites" }, version: 2 });
  });

  it("désigne les deux catalogues", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.designerParametres({ catalogueVoiesId: "k-voies", catalogueUnitesId: "k-unites" }, 0);

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ catalogueVoiesId: "k-voies", catalogueUnitesId: "k-unites" });
  });

  it("n'envoie pas de date de surveillance vide", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.changerSurveillance("a-1", "placement", "");

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({});
  });
  it("reprend une DDD sur la version lue, au chemin de la reprise (VM-01-R)", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.reprendre("a-1", { proposee: { nature: "CORRECTION_DDD", ddd: { voie: "IV", quantite: 14, unite: "G",
      effetDu: "2019-01-01" } }, motif: "Saisie erronée de la DDD", quantite: "1,4", unite: "G" }, 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: `${ANTIMICROBIENS}/a-1/ddd/correction`, corps: { voie: "IV", effetDu: "2019-01-01",
      motif: "Saisie erronée de la DDD", unite: "G", quantite: 1.4 }, version: 3 }]);
  });

  it("lit une page du journal des reprises (VM-01-R)", async () => {
    // Arrange
    const { pharmacie } = gateway();

    // Act
    const page = await pharmacie.listerReprises("a-1", 1);

    // Assert
    expect(page.elements[0]?.nature).toBe("ANNULATION_DDD");
    expect(page.elements[0]?.apres).toBeNull();
    expect(page.elements[0]?.auteur).toBe("Pharm. Rose Tremblay");
  });
});

import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { contratPatientGateway, FICHE_TREMBLAY } from "../../../test/contratPatientGateway";
import { PatientGatewayHttp } from "./PatientGatewayHttp";

function serveur(): ClientHttpFactice {
  return new ClientHttpFactice({
    "/api/v1/patients/recherches": (corps) => {
      const identifiant = (corps as { identifiant?: { codeType: string; valeur: string } }).identifiant;
      const trouve = identifiant === undefined || (identifiant.codeType === "NAS" && identifiant.valeur === "046454286");
      return { elements: trouve ? [FICHE_TREMBLAY] : [], page: 1, taille: 20, total: trouve ? 1 : 0, totalPages: trouve ? 1 : 0 };
    },
    "/api/v1/patients/p-1": () => ({ ...FICHE_TREMBLAY, identifiants: [{ ...FICHE_TREMBLAY.identifiants[0], installationId: null }] }),
    "/api/v1/patients/inconnu": () => {
      throw new ErreurApi(404, "patient.introuvable");
    },
    "/api/v1/patients/p-1/identifiants/i-1/demasquage": (corps) => {
      if ((corps as { motif: string }).motif.trim() === "") throw new ErreurApi(400, "commun.validation.invalide");
      return { valeur: "046454286" };
    },
    "/api/v1/patients/parametres": () => ({ catalogues: [], sexes: [] }),
    "/api/v1/referentiels/designations": () => undefined,
    "/api/v1/referentiels/types-identifiant": () => [{ id: "t-nas", code: "NAS", libelles: { "fr-CA": "NAS" }, sensibilite: "ELEVEE", estActif: true }],
  });
}

contratPatientGateway("adaptateur HTTP", () => new PatientGatewayHttp(serveur()));

describe("PatientGatewayHttp", () => {
  it("transmet les critères dans le corps et jamais dans l'URL", async () => {
    // Arrange
    const http = serveur();

    // Act
    await new PatientGatewayHttp(http).rechercher({ nom: " Tre ", dateNaissance: "1985-04-12", page: 2 });

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/patients/recherches", corps: { nom: "Tre", dateNaissance: "1985-04-12", page: 2, taille: 10, tri: "nom" } }]);
  });

  it("transmet la valeur d'identifiant recherchée dans le corps seulement (EF-025)", async () => {
    // Arrange
    const http = serveur();

    // Act
    await new PatientGatewayHttp(http).rechercherParIdentifiant({ codeType: "NAS", valeur: " 046454286 " }, 2);

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/patients/recherches",
      corps: { identifiant: { codeType: "NAS", valeur: "046454286" }, page: 2, taille: 10, tri: "nom" } }]);
  });

  it("écarte de la recherche un type inactif (EF-025)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/referentiels/types-identifiant": () => [
      { id: "t-nam", code: "NAM", libelles: { "fr-CA": "NAM" }, estActif: true },
      { id: "t-nas", code: "NAS", libelles: { "fr-CA": "NAS" }, estActif: false },
    ] });

    // Act
    const types = await new PatientGatewayHttp(http).typesRecherchables();

    // Assert
    expect(types.map((type) => type.code)).toEqual(["NAM"]);
  });

  it("encode les identifiants placés dans le chemin", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/a%2Fb": () => ({ ...FICHE_TREMBLAY, identifiants: [] }) });

    // Act
    const fiche = await new PatientGatewayHttp(http).consulter("a/b");

    // Assert
    expect(fiche.identifiants).toEqual([]);
  });

  it("lit le catalogue des sexes désigné et ses valeurs", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/parametres": () => ({ catalogueSexesId: "k-s",
      catalogues: [{ id: "k-s", code: "sexe", libelles: { "fr-CA": "Sexes" } }],
      sexes: [{ id: "s-f", code: "F", libelles: { "fr-CA": "Féminin" }, effetDu: "2020-01-01", estEnVigueur: true }] }) });

    // Act
    const parametres = await new PatientGatewayHttp(http).lireParametres();

    // Assert
    expect(parametres).toEqual({ catalogueSexesId: "k-s", catalogues: [{ id: "k-s", code: "sexe", libelles: { "fr-CA": "Sexes" } }],
      sexes: [{ id: "s-f", code: "F", libelles: { "fr-CA": "Féminin" }, estEnVigueur: true }] });
  });

  it("désigne un catalogue des sexes", async () => {
    // Arrange
    const http = serveur();

    // Act
    await new PatientGatewayHttp(http).designer("k-s");

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: "/api/v1/referentiels/designations", corps: { role: "patient.sexe", catalogueId: "k-s" } });
  });

  it("lit le sexe de la fiche", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p-9": () => ({ ...FICHE_TREMBLAY, identifiants: [], sexeId: "s-f" }) });

    // Act
    const fiche = await new PatientGatewayHttp(http).consulter("p-9");

    // Assert
    expect(fiche.sexeId).toBe("s-f");
  });
});

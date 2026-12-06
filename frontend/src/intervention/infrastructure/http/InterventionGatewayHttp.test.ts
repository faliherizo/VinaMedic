import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { AUCUN_FILTRE } from "../../domaine/regle/interventions";
import type { InterventionDto, InterventionResumeDto } from "../dto/InterventionDto";
import { InterventionGatewayHttp } from "./InterventionGatewayHttp";

const RESUME: InterventionResumeDto = {
  id: "i-1", patientId: "p-1", alerteId: "a-1", du: "2026-11-28", type: { code: "ARRET", libelles: { "fr-CA": "Arrêt" } },
  resultat: { code: "ACCEPTEE", libelles: { "fr-CA": "Acceptée" } }, recommandation: "Cesser", consigneeLe: "2026-11-28T10:00:00Z",
  consigneePar: "Pharm. Léa Roy", dernierSuiviDu: "2026-11-29", entrees: 2, version: 1,
};
const DETAIL: InterventionDto = {
  ...RESUME, alerteId: null, resultat: null, dernierSuiviDu: null, historique: [
    { rang: 1, nature: "CONSIGNATION", datee: "2026-11-28", le: "2026-11-28T10:00:00Z", par: "Pharm. Léa Roy",
      type: { code: "ARRET", libelles: { "fr-CA": "Arrêt" } }, texte: "Cesser" },
    { rang: 2, nature: "CORRECTION", datee: "2026-11-28", le: "2026-11-28T11:00:00Z", type: null,
      resultat: null, texte: "Cesser demain", motif: "Erreur de saisie" }],
};

describe("InterventionGatewayHttp (VM-12)", () => {
  it("lit une page d'interventions aux filtres combinés, chaque valeur en paramètre répété (VM-26)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      ["/api/v1/intervention/interventions?patientId=p-1&type=ARRET&type=DESESCALADE&resultat=ACCEPTEE&unite=u-1&du=2026-11-01"
        + "&au=2026-11-30&enAttente=true&page=2&taille=10"]: () => ({ elements: [RESUME], page: 2, totalPages: 2, total: 11 }) });

    // Act
    const page = await new InterventionGatewayHttp(http).listerInterventions({ patientId: "p-1", types: ["ARRET", "DESESCALADE"],
      resultats: ["ACCEPTEE"], unites: ["u-1"], du: "2026-11-01", au: "2026-11-30", enAttente: true }, 2);

    // Assert
    expect(page).toMatchObject({ page: 2, totalPages: 2, total: 11 });
    expect(page.elements[0]).toMatchObject({ id: "i-1", alerteId: "a-1", dernierSuiviDu: "2026-11-29", resultat: { code: "ACCEPTEE" } });
  });

  it("lit la première page sans filtre, champs facultatifs omis par le serveur", async () => {
    // Arrange
    const sansFacultatifs: InterventionResumeDto = { id: "i-1", patientId: "p-1", du: "2026-11-28", type: RESUME.type,
      recommandation: "Cesser", consigneeLe: "2026-11-28T10:00:00Z", entrees: 1, version: 0 };
    const http = new ClientHttpFactice({ "/api/v1/intervention/interventions?page=1&taille=10":
      () => ({ elements: [sansFacultatifs], page: 1, totalPages: 1, total: 1 }) });

    // Act
    const page = await new InterventionGatewayHttp(http).listerInterventions(AUCUN_FILTRE, 1);

    // Assert
    expect(page.elements[0]).toMatchObject({ alerteId: null, resultat: null, dernierSuiviDu: null, consigneePar: null });
  });

  it("lit les unités proposées au filtre sans l'identifiant d'installation", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/interventions/options": () => ({
      unites: [{ id: "u-1", nom: "Médecine 4e est", installationId: "i-1", installationNom: "Hôpital de Sept-Îles" }] }) });

    // Act
    const unites = await new InterventionGatewayHttp(http).listerUnitesFiltre();

    // Assert
    expect(unites).toEqual([{ id: "u-1", nom: "Médecine 4e est", installationNom: "Hôpital de Sept-Îles" }]);
  });

  it("lit une intervention et son historique, champs facultatifs absents ou nuls", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/interventions/i-1": () => DETAIL });

    // Act
    const intervention = await new InterventionGatewayHttp(http).lireIntervention("i-1");

    // Assert
    expect(intervention).toMatchObject({ alerteId: null, resultat: null, dernierSuiviDu: null });
    expect(intervention.historique).toEqual([
      { rang: 1, nature: "CONSIGNATION", datee: "2026-11-28", le: "2026-11-28T10:00:00Z", par: "Pharm. Léa Roy",
        type: { code: "ARRET", libelles: { "fr-CA": "Arrêt" } }, resultat: null, texte: "Cesser", motif: null },
      { rang: 2, nature: "CORRECTION", datee: "2026-11-28", le: "2026-11-28T11:00:00Z", par: null, type: null,
        resultat: null, texte: "Cesser demain", motif: "Erreur de saisie" }]);
  });

  it("lit les catalogues désignés et l'alerte à laquelle l'intervention répond", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/intervention/catalogues": () => ({ types: [{ code: "ARRET", libelles: { "fr-CA": "Arrêt" }, estEnVigueur: true }],
        resultats: [{ code: "REFUSEE", libelles: { "fr-CA": "Refusée" }, estEnVigueur: false }] }),
      "/api/v1/decision/alertes/a-1": () => ({ id: "a-1", patientId: "p-1", regle: { id: "r-1", code: "DUREE", libelles: { "fr-CA": "Durée" } },
        motif: { code: "decision.motif.duree-depassee", arguments: { molecule: "MERO" } }, etat: "NOUVELLE", version: 4 }),
    });
    const gateway = new InterventionGatewayHttp(http);

    // Act
    const catalogues = await gateway.listerCatalogues();

    // Assert
    expect(catalogues).toEqual({ types: [{ code: "ARRET", libelles: { "fr-CA": "Arrêt" }, estEnVigueur: true }],
      resultats: [{ code: "REFUSEE", libelles: { "fr-CA": "Refusée" }, estEnVigueur: false }] });
    expect(await gateway.lireAlerte("a-1")).toEqual({ id: "a-1", patientId: "p-1", regle: { code: "DUREE", libelles: { "fr-CA": "Durée" } },
      motif: { code: "decision.motif.duree-depassee", arguments: { molecule: "MERO" } }, version: 4 });
  });

  it("consigne avec la version de l'alerte, ou sans version hors alerte", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/interventions": () => ({ id: "i-9" }) });
    const gateway = new InterventionGatewayHttp(http);
    await gateway.consigner({ patientId: "p-1", alerte: null, type: "ARRET", recommandation: " Cesser ", resultat: "" });

    // Act
    const id = await gateway.consigner({ patientId: "p-1", alerte: { id: "a-1", version: 4 }, type: "", recommandation: "x",
      resultat: "ACCEPTEE" });

    // Assert
    expect(id).toBe("i-9");
    expect(http.appels).toEqual([
      { chemin: "/api/v1/intervention/interventions", corps: { patientId: "p-1", alerteId: null, type: "ARRET",
        recommandation: "Cesser", resultat: null } },
      { chemin: "/api/v1/intervention/interventions", corps: { patientId: "p-1", alerteId: "a-1", type: null, recommandation: "x",
        resultat: "ACCEPTEE" }, version: 4 }]);
  });

  it("suit et corrige une intervention sur la version lue (If-Match)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/interventions/i-1/suivis": () => undefined,
      "/api/v1/intervention/interventions/i-1/corrections": () => undefined });
    const gateway = new InterventionGatewayHttp(http);
    await gateway.suivre("i-1", { date: "2026-11-29", commentaire: "Appel", resultat: "" }, 1);

    // Act
    await gateway.corriger("i-1", { motif: "Erreur", type: "", resultat: "REFUSEE", recommandation: "" }, 2);

    // Assert
    expect(http.appels).toEqual([
      { chemin: "/api/v1/intervention/interventions/i-1/suivis", corps: { date: "2026-11-29", commentaire: "Appel", resultat: null },
        version: 1 },
      { chemin: "/api/v1/intervention/interventions/i-1/corrections", corps: { motif: "Erreur", type: null, resultat: "REFUSEE",
        recommandation: null }, version: 2 }]);
  });
});

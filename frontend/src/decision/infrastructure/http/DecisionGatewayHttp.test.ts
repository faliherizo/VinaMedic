import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { ContenuSaisi } from "../../domaine/modele/Decision";
import type { AlerteDto, RegleDto } from "../dto/DecisionDto";
import { DecisionGatewayHttp } from "./DecisionGatewayHttp";

const ALERTE: AlerteDto = {
  id: "a-1", patientId: "p-1", regle: { id: "r-1", code: "DUREE", libelles: { "fr-CA": "Durée" } }, strategie: "DUREE_DEPASSEE",
  nature: "ALERTE", priorite: { code: "URGENTE", rang: 1 }, etat: "REPORTEE", estNouvelleDuJour: false, reporteeAu: "2026-12-05",
  motif: { code: "decision.motif.duree-depassee", arguments: { molecule: "MERO" } }, suggestion: { "fr-CA": "Réévaluer" },
  constateLe: "2026-11-28T10:00:00Z", version: 3,
};
const REGLE: RegleDto = {
  id: "r-1", code: "DUREE", libelles: { "fr-CA": "Durée" }, version: 2, versions: [{ numero: 1, strategie: "DUREE_DEPASSEE",
    parametres: { dureeMaxJours: "7" }, priorite: "URGENTE", effetDu: "2026-01-02", suggestion: { "fr-CA": "Réévaluer" },
    delaiRearmementJours: 7, estActive: true, statut: "APPROUVEE", redigePar: "Rédacteur", estEnVigueur: true }],
};
const CONTENU: ContenuSaisi = { strategie: "DUREE_DEPASSEE", parametres: { dureeMaxJours: "5" }, priorite: "URGENTE", effetDu: "",
  suggestionFrancais: " Réévaluer ", suggestionAnglais: "Reassess", delaiRearmementJours: "x", estActive: true };

describe("DecisionGatewayHttp (VM-10)", () => {
  it("lit une page d'alertes filtrée", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/decision/alertes?etat=REPORTEE&priorite=URGENTE&nouvellesDuJour=true&page=2&taille=10":
      () => ({ elements: [ALERTE], page: 2, totalPages: 2, total: 11 }) });

    // Act
    const page = await new DecisionGatewayHttp(http).listerAlertes({ etat: "REPORTEE", priorite: "URGENTE", nouvellesDuJour: true }, 2);

    // Assert
    expect(page).toMatchObject({ page: 2, totalPages: 2, total: 11 });
    expect(page.elements[0]).toMatchObject({ id: "a-1", reporteeAu: "2026-12-05", version: 3 });
  });

  it("lit une alerte sans report, l'échelle de priorité et les stratégies", async () => {
    // Arrange
    const sansReport = { ...ALERTE, reporteeAu: undefined };
    const http = new ClientHttpFactice({
      "/api/v1/decision/alertes/a-1": () => sansReport,
      "/api/v1/decision/priorites": () => [{ code: "URGENTE", rang: 1, libelles: { "fr-CA": "Urgente" } }],
      "/api/v1/decision/strategies": () => [{ code: "DUREE_DEPASSEE", nature: "ALERTE", parametres: [
        { nom: "dureeMaxJours", type: "ENTIER", estObligatoire: true, minimum: 1, maximum: 90 },
        { nom: "molecules", type: "MOLECULES", estObligatoire: false }] }],
    });
    const gateway = new DecisionGatewayHttp(http);

    // Act
    const alerte = await gateway.lireAlerte("a-1");

    // Assert
    expect(alerte.reporteeAu).toBeNull();
    expect(await gateway.listerPriorites()).toEqual([{ code: "URGENTE", rang: 1, libelles: { "fr-CA": "Urgente" } }]);
    expect((await gateway.listerStrategies())[0]?.parametres).toEqual([
      { nom: "dureeMaxJours", type: "ENTIER", estObligatoire: true, minimum: 1, maximum: 90 },
      { nom: "molecules", type: "MOLECULES", estObligatoire: false, minimum: null, maximum: null }]);
  });

  it("envoie chaque action sur une alerte avec la version lue (If-Match)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/decision/alertes/a-1/vue": () => undefined,
      "/api/v1/decision/alertes/a-1/report": () => undefined, "/api/v1/decision/alertes/a-1/impertinence": () => undefined });
    const gateway = new DecisionGatewayHttp(http);
    await gateway.marquerVue("a-1", 3);
    await gateway.reporter("a-1", "", 4);

    // Act
    await gateway.declarerImpertinente("a-1", "Prophylaxie", 5);

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/decision/alertes/a-1/vue", corps: {}, version: 3 },
      { chemin: "/api/v1/decision/alertes/a-1/report", corps: { jusquAu: null }, version: 4 },
      { chemin: "/api/v1/decision/alertes/a-1/impertinence", corps: { motif: "Prophylaxie" }, version: 5 }]);
  });

  it("envoie la date de report choisie", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/decision/alertes/a-1/report": () => undefined });

    // Act
    await new DecisionGatewayHttp(http).reporter("a-1", "2026-12-05", 2);

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/decision/alertes/a-1/report", corps: { jusquAu: "2026-12-05" }, version: 2 }]);
  });

  it("lit les règles et une règle avec leurs versions", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/decision/regles?page=1&taille=10": () => ({ elements: [REGLE], page: 1, totalPages: 1, total: 1 }),
      "/api/v1/decision/regles/r-1": () => ({ ...REGLE, versions: [{ ...REGLE.versions[0], statut: "REFUSEE", decidePar: "A",
        motifRefus: "non", estEnVigueur: false }] }) });
    const gateway = new DecisionGatewayHttp(http);

    // Act
    const page = await gateway.listerRegles(1);

    // Assert
    expect(page.elements[0]?.versions[0]).toMatchObject({ redigePar: "Rédacteur", decidePar: null, motifRefus: null, estEnVigueur: true });
    expect((await gateway.lireRegle("r-1")).versions[0]).toMatchObject({ decidePar: "A", motifRefus: "non" });
  });

  it("crée une règle puis rédige, approuve et refuse ses versions sur la version lue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/decision/regles": () => ({ id: "r-9" }), "/api/v1/decision/regles/r-9/versions": () => undefined,
      "/api/v1/decision/regles/r-9/versions/2/approbation": () => undefined, "/api/v1/decision/regles/r-9/versions/3/refus": () => undefined });
    const gateway = new DecisionGatewayHttp(http);
    const id = await gateway.creerRegle({ code: " DUREE ", libelleFrancais: "Durée", libelleAnglais: " ", contenu: { ...CONTENU,
      effetDu: "2026-12-01", delaiRearmementJours: "3" } });
    await gateway.redigerVersion(id, CONTENU, 1);
    await gateway.approuverVersion(id, 2, 2);

    // Act
    await gateway.refuserVersion(id, 3, "Seuil trop bas", 3);

    // Assert
    expect(http.appels).toEqual([
      { chemin: "/api/v1/decision/regles", corps: { code: "DUREE", libelles: { "fr-CA": "Durée" }, strategie: "DUREE_DEPASSEE",
        parametres: { dureeMaxJours: "5" }, priorite: "URGENTE", effetDu: "2026-12-01", suggestion: { "fr-CA": "Réévaluer", "en-CA": "Reassess" },
        delaiRearmementJours: 3, estActive: true } },
      { chemin: "/api/v1/decision/regles/r-9/versions", corps: { strategie: "DUREE_DEPASSEE", parametres: { dureeMaxJours: "5" },
        priorite: "URGENTE", effetDu: null, suggestion: { "fr-CA": "Réévaluer", "en-CA": "Reassess" }, delaiRearmementJours: null,
        estActive: true }, version: 1 },
      { chemin: "/api/v1/decision/regles/r-9/versions/2/approbation", corps: {}, version: 2 },
      { chemin: "/api/v1/decision/regles/r-9/versions/3/refus", corps: { motif: "Seuil trop bas" }, version: 3 }]);
  });
});

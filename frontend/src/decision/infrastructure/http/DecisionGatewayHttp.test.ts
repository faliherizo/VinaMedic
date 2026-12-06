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
  lieu: { installationId: "i-1", installationCode: "HBC", uniteId: "u-1", uniteNom: "Soins intensifs" },
};
const REGLE: RegleDto = {
  id: "r-1", code: "DUREE", libelles: { "fr-CA": "Durée" }, version: 2, versions: [{ numero: 1, strategie: "DUREE_DEPASSEE",
    parametres: { dureeMaxJours: "7" }, priorite: "URGENTE", effetDu: "2026-01-02", suggestion: { "fr-CA": "Réévaluer" },
    delaiRearmementJours: 7, estActive: true, statut: "APPROUVEE", redigePar: "Rédacteur", estEnVigueur: true }],
};
const CONTENU: ContenuSaisi = { strategie: "DUREE_DEPASSEE", parametres: { dureeMaxJours: "5" }, priorite: "URGENTE", effetDu: "",
  suggestionFrancais: " Réévaluer ", suggestionAnglais: "Reassess", delaiRearmementJours: "x", estActive: true };

describe("DecisionGatewayHttp (VM-10)", () => {
  it("lit une page d'alertes aux filtres combinés, chaque valeur en paramètre répété, avec le lieu de l'usager (VM-26, VM-27)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ ["/api/v1/decision/alertes?patientId=p-1&etat=VUE&etat=REPORTEE&priorite=URGENTE&regle=DUREE&unite=u-1&unite=u-2"
      + "&nouvellesDuJour=true&page=2&taille=10"]: () => ({ elements: [ALERTE], page: 2, totalPages: 2, total: 11 }) });

    // Act
    const page = await new DecisionGatewayHttp(http).listerAlertes({ patientId: "p-1", etats: ["VUE", "REPORTEE"], priorites: ["URGENTE"],
      regles: ["DUREE"], unites: ["u-1", "u-2"], nouvellesDuJour: true }, 2);

    // Assert
    expect(page).toMatchObject({ page: 2, totalPages: 2, total: 11 });
    expect(page.elements[0]).toMatchObject({ id: "a-1", reporteeAu: "2026-12-05", version: 3,
      lieu: { installationCode: "HBC", uniteNom: "Soins intensifs" } });
  });

  it("lit les choix des filtres des alertes sans l'identifiant d'installation", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/decision/alertes/options": () => ({
      unites: [{ id: "u-1", nom: "Médecine 4e est", installationId: "i-1", installationNom: "Hôpital de Sept-Îles" }],
      regles: [{ code: "DUREE", libelles: { "fr-CA": "Durée" } }] }) });

    // Act
    const options = await new DecisionGatewayHttp(http).lireOptionsFiltresAlertes();

    // Assert
    expect(options).toEqual({ unites: [{ id: "u-1", nom: "Médecine 4e est", installationNom: "Hôpital de Sept-Îles" }],
      regles: [{ code: "DUREE", libelles: { "fr-CA": "Durée" } }] });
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

  it("lit les types de chirurgie, les cas d'un usager, d'une période et un cas (VM-11)", async () => {
    // Arrange
    const cas = { id: "c-1", patientId: "p-1", typeChirurgie: { code: "ORTHO-PTH", libelles: { "fr-CA": "Hanche" } },
      incisionLe: "2026-11-20T08:30:00", finLe: "2026-11-20T10:00:00", source: "SAISIE", saisieLe: "2026-11-20T15:00:00Z",
      estAnnulee: false, version: 0 };
    const annule = { ...cas, id: "c-2", saisiePar: "Ève", estAnnulee: true, motifAnnulation: "Doublon", version: 1 };
    const http = new ClientHttpFactice({
      "/api/v1/decision/types-chirurgie": () => [{ code: "ORTHO-PTH", libelles: { "fr-CA": "Hanche" } }],
      "/api/v1/decision/chirurgies?patientId=p-1&page=1&taille=10": () => ({ elements: [cas], page: 1, totalPages: 1, total: 1 }),
      "/api/v1/decision/chirurgies?du=2026-11-01&au=2026-11-30&page=2&taille=10": () => ({ elements: [annule], page: 2, totalPages: 2,
        total: 11 }),
      "/api/v1/decision/chirurgies/c-2": () => annule,
    });
    const gateway = new DecisionGatewayHttp(http);

    // Act
    const page = await gateway.listerChirurgiesUsager("p-1", 1);

    // Assert
    expect(page.elements[0]).toEqual({ id: "c-1", patientId: "p-1", type: { code: "ORTHO-PTH", libelles: { "fr-CA": "Hanche" } },
      incisionLe: "2026-11-20T08:30:00", finLe: "2026-11-20T10:00:00", saisiePar: null, estAnnulee: false, motifAnnulation: null,
      version: 0 });
    expect(await gateway.listerTypesChirurgie()).toEqual([{ code: "ORTHO-PTH", libelles: { "fr-CA": "Hanche" } }]);
    expect((await gateway.listerChirurgiesPeriode({ du: "2026-11-01", au: "2026-11-30" }, 2)).total).toBe(11);
    expect(await gateway.lireChirurgie("c-2")).toMatchObject({ saisiePar: "Ève", motifAnnulation: "Doublon", version: 1 });
  });

  it("saisit un cas (champ vide envoyé nul) et l'annule sur la version lue (VM-11)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/decision/chirurgies": () => ({ id: "c-9" }),
      "/api/v1/decision/chirurgies/c-9/annulation": () => undefined });
    const gateway = new DecisionGatewayHttp(http);
    const id = await gateway.saisirChirurgie({ patientId: "p-1", typeChirurgie: " ", incisionLe: "2026-11-20T08:30", finLe: "" });

    // Act
    await gateway.annulerChirurgie(id, "Doublon", 2);

    // Assert
    expect(http.appels).toEqual([
      { chemin: "/api/v1/decision/chirurgies", corps: { patientId: "p-1", typeChirurgie: null, incisionLe: "2026-11-20T08:30", finLe: null } },
      { chemin: "/api/v1/decision/chirurgies/c-9/annulation", corps: { motif: "Doublon" }, version: 2 }]);
  });

  it("lit la conformité d'une période, taux absent rendu nul (VM-11)", async () => {
    // Arrange
    const ligne = { regle: { id: "r-1", code: "MOMENT", libelles: { "fr-CA": "Moment" } }, strategie: "PROPHYLAXIE_MOMENT", jugees: 4,
      conformes: 3, nonConformes: 1, sansObjet: 0, tauxConformite: 75 };
    const http = new ClientHttpFactice({ "/api/v1/decision/antibioprophylaxie/conformite?du=2026-11-01&au=2026-11-30": () => ({
      du: "2026-11-01", au: "2026-11-30", chirurgies: 4, regles: [ligne, { ...ligne, regle: { ...ligne.regle, id: "r-2" },
        jugees: 0, conformes: 0, nonConformes: 0, sansObjet: 4, tauxConformite: undefined }] }) });

    // Act
    const conformite = await new DecisionGatewayHttp(http).lireConformite({ du: "2026-11-01", au: "2026-11-30" });

    // Assert
    expect(conformite.chirurgies).toBe(4);
    expect(conformite.regles.map((regle) => regle.tauxConformite)).toEqual([75, null]);
  });
});

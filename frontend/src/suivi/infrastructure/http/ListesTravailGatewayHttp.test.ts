import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { CRITERES_PAR_DEFAUT } from "../../domaine/regle/listesTravail";
import type { ListeTravailDto, PageDto, UsagerListeDto } from "../dto/ListesTravailDto";
import { ListesTravailGatewayHttp } from "./ListesTravailGatewayHttp";

const LISTE: ListeTravailDto = { id: "l/1", nom: "Médecine", nature: "UNITE", uniteId: "u-1", version: 2 };
const UNITE = { id: "u-1", nom: "Médecine 4e est", installationId: "i-1", installationNom: "Hôpital" };
const USAGER: UsagerListeDto = { patientId: "p-1", origine: "PORTEE", alertes: { ouvertes: 0, nouvellesDuJour: 0 } };

function pageDe<T>(elements: readonly T[]): PageDto<T> {
  return { elements, page: 1, taille: 10, total: elements.length, totalPages: 1 };
}

describe("ListesTravailGatewayHttp", () => {
  it("lit les listes, une liste (identifiant encodé) et les options", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/listes-travail?page=2&taille=10": () => pageDe([LISTE]),
      "/api/v1/listes-travail/l%2F1": () => LISTE,
      "/api/v1/listes-travail/options": () => ({ unites: [UNITE], specialites: [{ code: "MED" }] }) });
    const gateway = new ListesTravailGatewayHttp(http);

    // Act
    const page = await gateway.listerListes(2);

    // Assert
    expect(page.elements[0]).toEqual({ id: "l/1", nom: "Médecine", nature: "UNITE", uniteId: "u-1", specialiteCode: null, version: 2 });
    expect((await gateway.lireListe("l/1")).version).toBe(2);
    expect(await gateway.lireOptions()).toEqual({ unites: [UNITE], specialites: [{ code: "MED", libelles: {} }] });
  });

  it("crée une liste en n'envoyant que la référence de sa portée, et la renomme sur la version lue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/listes-travail": () => LISTE, "PUT /api/v1/listes-travail/l%2F1": () => undefined });
    const gateway = new ListesTravailGatewayHttp(http);

    // Act
    await gateway.creerListe({ nom: " Médecine ", nature: "UNITE", uniteId: "u-1", specialiteCode: "MED" });

    // Assert
    await gateway.renommerListe("l/1", " Chirurgie ", 2);
    expect(http.appels).toEqual([{ chemin: "/api/v1/listes-travail", corps: { nom: "Médecine", nature: "UNITE", uniteId: "u-1" } },
      { chemin: "PUT /api/v1/listes-travail/l%2F1", corps: { nom: "Chirurgie" }, version: 2 }]);
  });

  it("consulte et exporte les usagers selon le tri et le filtre", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/listes-travail/l-1/usagers?tri=AGE&ordre=desc&enAlerte=true&medecin=MD-1&medecin=MD-2&motif=PNEU&specialite=MED&page=1&taille=10":
        () => pageDe([USAGER]),
      "/api/v1/listes-travail/l-1/export?format=xlsx&tri=AGE&ordre=desc&enAlerte=true&medecin=MD-1&medecin=MD-2&motif=PNEU&specialite=MED":
        () => "classeur",
      "/api/v1/listes-travail/l-1/export?format=xlsx&tri=PRIORITE&ordre=asc": () => "classeur" });
    const gateway = new ListesTravailGatewayHttp(http);
    const criteres = { tri: "AGE" as const, ordre: "desc" as const, enAlerte: true, medecins: ["MD-1", "MD-2"], motifs: ["PNEU"],
      specialites: ["MED"] };

    // Act
    const page = await gateway.consulterUsagers("l-1", criteres, 1);

    // Assert
    expect(page.elements[0]?.sejour).toBeNull();
    expect((await gateway.exporter("l-1", criteres)).nom).toContain("export");
    expect((await gateway.exporter("l-1", CRITERES_PAR_DEFAUT)).nom).toContain("export");
  });

  it("lit les valeurs des filtres de la liste, un libellé absent valant aucun", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/listes-travail/l%2F1/valeurs-filtres": () => ({
      medecins: [{ code: "MD-1", nom: "Dre Roy" }], motifs: [{ code: "PNEU", libelles: { "fr-CA": "Pneumonie" } }],
      specialites: [{ code: "MED" }] }) });
    const gateway = new ListesTravailGatewayHttp(http);

    // Act
    const valeurs = await gateway.lireValeursFiltres("l/1");

    // Assert
    expect(valeurs).toEqual({ medecins: [{ code: "MD-1", nom: "Dre Roy" }],
      motifs: [{ code: "PNEU", libelles: { "fr-CA": "Pneumonie" } }], specialites: [{ code: "MED", libelles: {} }] });
  });

  it("inscrit un usager puis modifie son entrée sur la version lue, une annotation vide valant aucune", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/listes-travail/l-1/usagers": () => ({ patientId: "p-1", estRetire: false, annotation: "À revoir", version: 0 }),
      "PUT /api/v1/listes-travail/l-1/usagers/p%2F1": () => undefined });
    const gateway = new ListesTravailGatewayHttp(http);

    // Act
    const entree = await gateway.inscrireUsager("l-1", "p-1", { annotation: " À revoir ", estRetire: false });

    // Assert
    await gateway.modifierUsager("l-1", "p/1", { annotation: "  ", estRetire: true }, 4);
    expect(entree).toEqual({ patientId: "p-1", estRetire: false, annotation: "À revoir", version: 0 });
    expect(http.appels.map((appel) => appel.corps)).toEqual([{ patientId: "p-1", annotation: "À revoir", estRetire: false },
      { annotation: null, estRetire: true }]);
    expect(http.appels[1]?.version).toBe(4);
  });

  it("lit le suivi, le prend en charge pour soi ou pour autrui, le transfère, liste les destinataires", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p-1/suivi": () => ({ estSuivi: false }),
      "PUT /api/v1/patients/p-1/suivi": () => undefined,
      "/api/v1/suivi/destinataires?page=1&taille=10": () => pageDe([{ id: "u-1", nom: "Julie Roy" }]) });
    const gateway = new ListesTravailGatewayHttp(http);

    // Act
    const suivi = await gateway.lireSuivi("p-1");

    // Assert
    await gateway.prendreEnCharge("p-1", null);
    await gateway.prendreEnCharge("p-1", "u-2");
    await gateway.transferer("p-1", "u-3", 5);
    expect(suivi).toEqual({ estSuivi: false, responsable: null, estMoi: false, depuis: null, version: null });
    expect(http.appels.slice(1).map((appel) => [appel.corps, appel.version])).toEqual([[{}, undefined],
      [{ destinataireId: "u-2" }, undefined], [{ destinataireId: "u-3" }, 5]]);
    expect((await gateway.listerDestinataires(1)).elements).toEqual([{ id: "u-1", nom: "Julie Roy" }]);
  });

  it("laisse passer le refus de l'API", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/listes-travail/l-9": () => { throw new ErreurApi(404, "suivi.liste-travail-introuvable"); } });

    // Act & Assert
    await expect(new ListesTravailGatewayHttp(http).lireListe("l-9")).rejects.toMatchObject({ statut: 404 });
  });
});

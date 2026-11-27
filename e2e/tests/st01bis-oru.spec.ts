import { expect, test, type APIRequestContext } from "../src/session";
import {
  catalogueFixe, creerConnecteur, creerInstallation, designerLaboratoire, envoyerHl7, nomUnique, resultatsDuDossier, valeurFixe,
  valeurUnique,
} from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST01BIS } from "../src/donnees";

/** Catalogues fixes, valeurs et correspondances du SIL E2E, puis un connecteur propre au test ; renvoie le connecteur. */
async function preparer(request: APIRequestContext): Promise<{ readonly connecteur: string; readonly specimens: string;
  readonly organismes: string }> {
  const { tenant, catalogues, valeurs, connecteur } = ST01BIS;
  const specimens = await catalogueFixe(request, tenant, catalogues.specimens.code, catalogues.specimens.libelle);
  const organismes = await catalogueFixe(request, tenant, catalogues.organismes.code, catalogues.organismes.libelle);
  await valeurFixe({ api: request, tenant, catalogue: specimens }, valeurs.specimen, connecteur.systemeSource);
  await valeurFixe({ api: request, tenant, catalogue: organismes }, valeurs.organisme, connecteur.systemeSource);
  const sexes = await catalogueFixe(request, tenant, ST01BIS.sexe.catalogue.code, ST01BIS.sexe.catalogue.libelle);
  await valeurFixe({ api: request, tenant, catalogue: sexes }, ST01BIS.sexe.valeur, connecteur.systemeSource);
  const installation = await creerInstallation(request, tenant, valeurUnique(ST01BIS.installation.gabaritCode), ST01BIS.installation.nom);
  const code = valeurUnique(connecteur.gabaritCode);
  await creerConnecteur(request, tenant, { code, nom: connecteur.nom, systemeSource: connecteur.systemeSource,
    installationId: installation, typeDossier: connecteur.typeDossier });
  return { connecteur: code, specimens, organismes };
}

function oru(champs: { readonly dossier: string; readonly identifiant: string; readonly statut: string; readonly organisme: string },
  controle = valeurUnique("ORU-######")) {
  return messageHl7(ST01BIS.message, { ...champs, controle, nom: nomUnique(ST01BIS.patient.nom),
    prenom: ST01BIS.patient.prenom, naissance: ST01BIS.patient.naissance, specimen: ST01BIS.valeurs.specimen.codeSource });
}

/** ST-01 bis — paramètres désignés dans l'interface ; ORU^R01 déposés par l'API comme le ferait le moteur d'interface. */
test.describe("ST-01 bis — réception des résultats de laboratoire", () => {
  test("les paramètres désignés dans l'interface traduisent un résultat, puis sa correction (CA-1, CA-2, CA-6)",
    async ({ page, request }) => {
      // Arrange
      const { connecteur } = await preparer(request);
      const { catalogues } = ST01BIS;
      await page.goto("/administration/laboratoire");
      await page.getByRole("button", { name: "Modifier les paramètres" }).click();
      const modale = page.getByRole("dialog");
      await modale.getByLabel("Catalogue des types de spécimen").selectOption({
        label: `${catalogues.specimens.code} — ${catalogues.specimens.libelle}` });
      await modale.getByLabel("Catalogue des organismes").selectOption({
        label: `${catalogues.organismes.code} — ${catalogues.organismes.libelle}` });
      await modale.getByLabel("Codes d'observation d'organisme (OBX-3)").fill(ST01BIS.codeObservation);
      await verifierConformite(page);
      await modale.getByRole("button", { name: "Enregistrer les paramètres" }).click();
      await expect(page.getByRole("definition").filter({ hasText: ST01BIS.codeObservation })).toBeVisible();
      await verifierConformite(page);
      const champs = { dossier: valeurUnique(ST01BIS.patient.gabaritDossier), identifiant: valeurUnique(ST01BIS.resultat.gabaritIdentifiant),
        organisme: ST01BIS.valeurs.organisme.codeSource };
      const preliminaire = await envoyerHl7(request, ST01BIS.tenant, connecteur, oru({ ...champs, statut: "P" }));

      // Act
      const correction = await envoyerHl7(request, ST01BIS.tenant, connecteur, oru({ ...champs, statut: "C" }));

      // Assert
      expect(await preliminaire.json()).toMatchObject({ statut: ST01BIS.attendus.traite });
      expect(await correction.json()).toMatchObject({ statut: ST01BIS.attendus.traite, doublon: false });
      const resultats = await resultatsDuDossier(request, ST01BIS.tenant, champs.dossier);
      expect(resultats).toHaveLength(1);
      expect(resultats[0]).toMatchObject({ identifiantSource: champs.identifiant, systemeSource: ST01BIS.connecteur.systemeSource,
        versions: ST01BIS.attendus.statuts.map((statut) => ({ statut })) });
    });

  test("un organisme sans correspondance apparaît dans la file des exceptions, sans rien enregistrer (CA-3)",
    async ({ page, request }) => {
      // Arrange
      const { connecteur, specimens, organismes } = await preparer(request);
      await designerLaboratoire(request, ST01BIS.tenant, { catalogueSpecimensId: specimens, catalogueOrganismesId: organismes,
        codesObservationOrganisme: ST01BIS.codesObservationOrganisme });
      const dossier = valeurUnique(ST01BIS.patient.gabaritDossier);
      const controle = valeurUnique("ORU-######");
      const message = oru({ dossier, identifiant: valeurUnique(ST01BIS.resultat.gabaritIdentifiant), statut: "F",
        organisme: ST01BIS.organismeInconnu }, controle);

      // Act
      const reponse = await envoyerHl7(request, ST01BIS.tenant, connecteur, message);

      // Assert
      expect(await reponse.json()).toMatchObject({ statut: "EXCEPTION" });
      expect(await resultatsDuDossier(request, ST01BIS.tenant, dossier)).toEqual([]);
      await page.goto("/administration/integration");
      const ligne = page.getByRole("row").filter({ hasText: controle });
      await expect(ligne.getByRole("cell", { name: connecteur, exact: true })).toBeVisible();
      await expect(ligne.getByRole("cell", { name: ST01BIS.attendus.motifOrganismeAbsent })).toBeVisible();
      await verifierConformite(page);
    });
});

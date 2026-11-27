import { expect, test } from "../src/session";
import { creerConnecteur, creerInstallation, creerUnite, envoyerHl7, nomUnique, sejoursDuDossier, valeurUnique } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST01 } from "../src/donnees";

/** ST-01 — connecteur configuré dans l'interface ; messages ADT déposés par l'API comme le ferait le moteur d'interface. */
test.describe("ST-01 — réception des messages ADT", () => {
  test("un connecteur créé dans l'interface admet puis fait sortir un patient (CA-1, CA-2, CA-6)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(ST01.connecteur.gabaritCode);
    const codeInstallation = valeurUnique(ST01.installation.gabaritCode);
    const installation = await creerInstallation(request, ST01.tenant, codeInstallation, ST01.installation.nom);
    await creerUnite(request, ST01.tenant, installation, ST01.unite);
    await page.goto("/administration/integration");
    await page.getByRole("button", { name: "Nouveau connecteur" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(ST01.connecteur.nom);
    await modale.getByLabel("Système source", { exact: true }).fill(ST01.connecteur.systemeSource);
    await modale.getByLabel("Installation émettrice").selectOption({ label: `${codeInstallation} — ${ST01.installation.nom}` });
    await modale.getByLabel("Type d'identifiant du dossier (MR)").selectOption(ST01.connecteur.typeDossier);
    await modale.getByLabel("Type d'identifiant provincial (JHN)").selectOption(ST01.connecteur.typeProvincial);
    await verifierConformite(page);
    await modale.getByRole("button", { name: "Enregistrer le connecteur" }).click();
    await filtrerListe(page, code);
    await expect(page.getByRole("cell", { name: `${code} — ${ST01.connecteur.nom}` })).toBeVisible();
    await verifierConformite(page);
    const champs = { dossier: valeurUnique(ST01.patient.gabaritDossier), visite: valeurUnique(ST01.visite.gabaritNumero),
      nom: nomUnique(ST01.patient.nom), prenom: ST01.patient.prenom, naissance: ST01.patient.naissance, unite: ST01.unite.code };
    const admission = messageHl7(ST01.admission, { ...champs, controle: valeurUnique("A01-######") });
    await envoyerHl7(request, ST01.tenant, code, admission);
    const doublon = await envoyerHl7(request, ST01.tenant, code, admission);

    // Act
    const sortie = await envoyerHl7(request, ST01.tenant, code, messageHl7(ST01.sortie, { ...champs,
      controle: valeurUnique("A03-######") }));

    // Assert
    expect(await doublon.json()).toMatchObject({ statut: ST01.attendus.traite, doublon: true });
    expect(await sortie.json()).toMatchObject({ statut: ST01.attendus.traite, doublon: false });
    const sejours = await sejoursDuDossier(request, ST01.tenant, champs.dossier);
    expect(sejours).toHaveLength(1);
    expect(sejours[0]).toMatchObject({ numeroVisite: champs.visite, sortiLe: "2026-11-05T11:30:00",
      mouvements: [{ nature: "ADMISSION" }, { nature: "SORTIE" }] });
  });

  test("un message à l'unité inconnue apparaît dans la file des exceptions, sans rien enregistrer (CA-3)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(ST01.connecteur.gabaritCode);
    const codeInstallation = valeurUnique(ST01.installation.gabaritCode);
    const installation = await creerInstallation(request, ST01.tenant, codeInstallation, ST01.installation.nom);
    await creerUnite(request, ST01.tenant, installation, ST01.unite);
    await creerConnecteur(request, ST01.tenant, { code, nom: ST01.connecteur.nom, systemeSource: ST01.connecteur.systemeSource,
      installationId: installation, typeDossier: ST01.connecteur.typeDossier });
    const controle = valeurUnique("ICU-######");
    const dossier = valeurUnique(ST01.patient.gabaritDossier);

    // Act
    const reponse = await envoyerHl7(request, ST01.tenant, code, messageHl7(ST01.admission, { controle, dossier,
      visite: valeurUnique(ST01.visite.gabaritNumero), nom: nomUnique(ST01.patient.nom), prenom: ST01.patient.prenom,
      naissance: ST01.patient.naissance, unite: ST01.uniteInconnue }));

    // Assert
    expect(await reponse.json()).toMatchObject({ statut: "EXCEPTION" });
    expect(await sejoursDuDossier(request, ST01.tenant, dossier)).toEqual([]);
    await page.goto("/administration/integration");
    const ligne = page.getByRole("row").filter({ hasText: controle });
    await expect(ligne.getByRole("cell", { name: code, exact: true })).toBeVisible();
    await expect(ligne.getByRole("cell", { name: ST01.attendus.motifUniteInconnue })).toBeVisible();
    await verifierConformite(page);
  });
});

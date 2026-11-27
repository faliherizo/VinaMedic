import { expect, test } from "../src/session";
import { creerConnecteur, creerInstallation, creerUnite, nomUnique, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST01, ST10 } from "../src/donnees";

/** ST-10 — un lot d'historique HL7 rejoué par l'écran de migration : rapport de réconciliation, rejet motivé, rejeu sans doublon. */
test.describe("ST-10 — migration des données historiques", () => {
  test("le rapport du lot compte le message traité et le rejet motivé ; le rejeu ne crée aucun doublon (CA-1 à CA-3)",
    async ({ page, request }) => {
      // Arrange
      const code = valeurUnique(ST01.connecteur.gabaritCode);
      const codeInstallation = valeurUnique(ST01.installation.gabaritCode);
      const installation = await creerInstallation(request, ST01.tenant, codeInstallation, ST01.installation.nom);
      await creerUnite(request, ST01.tenant, installation, ST01.unite);
      await creerConnecteur(request, ST01.tenant, { code, nom: ST01.connecteur.nom, systemeSource: ST01.connecteur.systemeSource,
        installationId: installation, typeDossier: ST01.connecteur.typeDossier });
      const champs = { dossier: valeurUnique(ST01.patient.gabaritDossier), visite: valeurUnique(ST01.visite.gabaritNumero),
        nom: nomUnique(ST01.patient.nom), prenom: ST01.patient.prenom, naissance: ST01.patient.naissance, unite: ST01.unite.code };
      const lot = [ST10.enveloppe.debut, messageHl7(ST01.admission, { ...champs, controle: valeurUnique("HIST-######") }),
        messageHl7(ST01.admission, { ...champs, unite: ST01.uniteInconnue, controle: valeurUnique("HIST-######") }), ST10.enveloppe.fin]
        .join("\n");
      const fichier = { name: ST10.fichier, mimeType: "text/plain", buffer: Buffer.from(lot, "utf-8") };
      await page.goto("/administration/migration");
      await page.getByLabel("Connecteur").selectOption({ label: `${code} — ${ST01.connecteur.nom}` });
      await page.getByLabel("Fichier du lot").setInputFiles(fichier);
      await page.getByRole("button", { name: "Charger le lot" }).click();
      const rapport = page.getByRole("region", { name: `Rapport de réconciliation — ${code}` });
      await expect(rapport.getByText("Messages lus").locator("xpath=following-sibling::dd")).toHaveText(ST10.attendus.lus);
      await expect(rapport.getByText("Rejetés", { exact: true }).locator("xpath=following-sibling::dd")).toHaveText(ST10.attendus.rejetes);
      await expect(rapport.getByRole("cell", { name: ST10.attendus.causeUniteInconnue })).toBeVisible();
      await verifierConformite(page);
      await page.getByLabel("Fichier du lot").setInputFiles(fichier);

      // Act
      await page.getByRole("button", { name: "Charger le lot" }).click();

      // Assert
      await expect(rapport.getByText("Doublons", { exact: true }).locator("xpath=following-sibling::dd")).toHaveText(ST10.attendus.doublons);
      await expect(rapport.getByText("Traités", { exact: true }).locator("xpath=following-sibling::dd")).toHaveText("0");
      await verifierConformite(page);
    });
});

import { expect, test } from "../src/session";
import { configurerType, creerPatient, masque, normaliser } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { ST13 } from "../src/donnees";

/** ST-13 — identifiants patient configurables : critères CA-3, CA-5, CA-7 et types configurés (UI-31 à UI-33). */
test.describe("ST-13 — identifiants patient", () => {
  for (const gabarit of ST13.patients) {
    const identifiant = gabarit.identifiants[0] ?? { codeType: "", libelle: "", gabaritValeur: "", visibles: 0 };

    test(`${gabarit.cas} : trouvé par son nom, identifiant masqué sur la fiche (CA-3)`, async ({ page, request }) => {
      // Arrange
      const patient = await creerPatient(request, ST13.tenant, gabarit);
      const valeur = patient.valeurs[0] ?? "";
      await page.goto("/patients");
      await page.getByLabel("Nom (début)").fill(patient.nom);
      await page.getByRole("button", { name: "Rechercher", exact: true }).click();

      // Act
      await page.getByRole("link", { name: patient.nom }).click();

      // Assert
      await expect(page.getByRole("heading", { level: 2, name: `${gabarit.prenom} ${patient.nom}` })).toBeVisible();
      await expect(page.getByText(identifiant.libelle, { exact: true })).toBeVisible();
      await expect(page.getByText(masque(valeur, identifiant.visibles), { exact: true })).toBeVisible();
      await expect(page.locator("main")).not.toContainText(normaliser(valeur));
      await verifierConformite(page);
    });

    test(`${gabarit.cas} : démasqué avec un motif, valeur affichée dans la modale (CA-5)`, async ({ page, request }) => {
      // Arrange
      const patient = await creerPatient(request, ST13.tenant, gabarit);
      await page.goto(`/patients/${patient.id}`);
      await page.getByRole("button", { name: `Afficher ${identifiant.libelle}` }).click();
      const modale = page.getByRole("dialog");
      await modale.getByLabel("Motif de la consultation").fill(ST13.motif);

      // Act
      await modale.getByRole("button", { name: "Afficher la valeur" }).click();

      // Assert
      await expect(modale.locator("output")).toHaveText(normaliser(patient.valeurs[0] ?? ""));
      await verifierConformite(page);
    });
  }

  test("un patient d'un autre tenant est introuvable par la recherche (CA-7, isolation)", async ({ page, request }) => {
    // Arrange
    await configurerType(request, ST13.tenantVoisin, ST13.typeVoisin);
    const voisin = await creerPatient(request, ST13.tenantVoisin, ST13.premierPatient);

    // Act
    await page.goto(`/patients?nom=${voisin.nom}`);

    // Assert
    await expect(page.getByText("Aucun patient ne correspond à ces critères.")).toBeVisible();
  });

  for (const type of ST13.typesAttendus) {
    test(`type ${type.code} : sensibilité ${type.sensibilite}, ${type.etat.toLowerCase()} (UI-33)`, async ({ page }) => {
      // Arrange
      await page.goto("/administration/types-identifiant");
      await filtrerListe(page, type.libelle);

      // Act
      const ligne = page.getByRole("row").filter({ hasText: type.libelle });

      // Assert
      await expect(ligne).toContainText(type.code);
      await expect(ligne).toContainText(type.sensibilite);
      await expect(ligne).toContainText(type.etat);
    });
  }
});

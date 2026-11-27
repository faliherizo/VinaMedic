import { expect, test } from "../src/session";
import { installationFixe, nomUnique, sejoursDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST15 } from "../src/donnees";
import { envoyerMllp } from "../src/mllp";

/**
 * ST-15 — réception HL7 par MLLP sur la pile conteneurisée : l'écouteur de démonstration (tenant local, connecteur E2E-MLLP) reçoit un
 * A01 comme le ferait le moteur d'interface, l'accuse AA et l'applique (CA-1) ; l'écran Intégration montre l'écouteur (règle 11).
 */
test.describe("ST-15 — réception HL7 par MLLP", () => {
  test("un A01 en trame MLLP reçoit un accusé AA et admet le patient (CA-1)", async ({ request }) => {
    // Arrange
    await installationFixe(request, ST15.tenant, { ...ST15.installation, connecteur: ST15.connecteur });
    const controle = valeurUnique("MLLP-######");
    const dossier = valeurUnique(ST15.patient.gabaritDossier);
    const message = messageHl7(ST15.admission, { controle, dossier, nom: nomUnique(ST15.patient.nom), prenom: ST15.patient.prenom,
      naissance: ST15.patient.naissance, unite: ST15.installation.unites[0]?.code ?? "", visite: valeurUnique(ST15.visite.gabaritNumero) });

    // Act
    const accuse = await envoyerMllp(message);

    // Assert
    expect(accuse).toContain(`\rMSA|AA|${controle}|`);
    expect(await sejoursDuDossier(request, ST15.tenant, dossier)).toHaveLength(1);
  });

  test("l'écran Intégration présente l'écouteur MLLP du connecteur", async ({ page }) => {
    // Act
    await page.goto("/administration/integration");

    // Assert
    const ligne = page.getByRole("table", { name: "Écouteurs MLLP des connecteurs" }).getByRole("row", { name: new RegExp(ST15.connecteur.code) });
    await expect(ligne).toContainText(ST15.attendus.chiffrement);
    await expect(ligne).toContainText(ST15.attendus.etat);
    await verifierConformite(page);
  });
});

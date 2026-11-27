import { expect, test, type APIRequestContext } from "../src/session";
import { envoyerHl7, installationFixe, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST04, ST13BIS } from "../src/donnees";

/** Installation et connecteur CLINIBASE fixes, identiques pour toutes les largeurs. */
async function preparer(request: APIRequestContext): Promise<void> {
  await installationFixe(request, ST13BIS.tenant, { ...ST13BIS.installation, unites: [ST04.unites.urgence],
    connecteur: { code: ST13BIS.connecteur.code, nom: ST04.connecteur.nom, systemeSource: ST04.connecteur.systemeSource,
      typeDossier: ST04.connecteur.typeDossier, typeProvincial: ST04.connecteur.typeProvincial } });
}

/** A01 d'un patient unique dont PID-8 porte ce code de sexe. */
function admission(sexe: string) {
  const champs = { dossier: valeurUnique(ST04.patient.gabaritDossier), nom: nomUnique(ST04.patient.nom), prenom: ST04.patient.prenom,
    naissance: ST04.patient.naissance, visite: valeurUnique(ST04.visite.gabaritNumero), controle: valeurUnique("ST13BIS-######"), sexe };
  return { dossier: champs.dossier, message: messageHl7(ST13BIS.admission, champs) };
}

test.describe("ST-13 bis — sexe du patient", () => {
  test("le sexe transmis par PID-8 est traduit et affiché sur la fiche ; le catalogue désigné est visible (CA-1, CA-3)",
    async ({ page, request }) => {
      // Arrange
      await preparer(request);
      const recu = admission(ST13BIS.sexes.traduit);
      await envoyerHl7(request, ST13BIS.tenant, ST13BIS.connecteur.code, recu.message);
      const patient = await patientDuDossier(request, ST13BIS.tenant, recu.dossier) ?? "";
      await page.goto("/administration/patients");
      await expect(page.getByRole("definition")).toHaveText(ST13BIS.catalogueDesigne);
      await verifierConformite(page);

      // Act
      await page.goto(`/patients/${patient}`);

      // Assert
      await expect(page.getByText(ST13BIS.attendus.fiche)).toBeVisible();
      await verifierConformite(page);
    });

  test("un code de sexe sans correspondance met le message en exception (CA-4)", async ({ request }) => {
    // Arrange
    await preparer(request);
    const recu = admission(ST13BIS.sexes.sansCorrespondance);

    // Act
    const reponse = await envoyerHl7(request, ST13BIS.tenant, ST13BIS.connecteur.code, recu.message);

    // Assert
    expect(await reponse.json()).toMatchObject({ statut: ST13BIS.attendus.exception, motif: ST13BIS.attendus.motif });
  });
});

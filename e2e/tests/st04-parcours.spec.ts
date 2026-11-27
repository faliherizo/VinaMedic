import { expect, test, type APIRequestContext } from "../src/session";
import { creerConnecteur, creerInstallation, creerUnite, envoyerHl7, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST04, type GabaritHl7 } from "../src/donnees";

/** Installation, unités et connecteur ADT propres au test ; renvoie le code du connecteur. */
async function installationAvecConnecteur(request: APIRequestContext, gabarit: { readonly gabaritCode: string; readonly nom: string }) {
  const code = valeurUnique(gabarit.gabaritCode);
  const installation = await creerInstallation(request, ST04.tenant, code, gabarit.nom);
  await creerUnite(request, ST04.tenant, installation, ST04.unites.urgence);
  await creerUnite(request, ST04.tenant, installation, ST04.unites.medecine);
  const connecteur = valeurUnique(ST04.connecteur.gabaritCode);
  await creerConnecteur(request, ST04.tenant, { code: connecteur, nom: ST04.connecteur.nom, systemeSource: ST04.connecteur.systemeSource,
    installationId: installation, typeDossier: ST04.connecteur.typeDossier, typeProvincial: ST04.connecteur.typeProvincial });
  return { code, installation, connecteur };
}

test.describe("ST-04 — parcours régional", () => {
  test("la fiche montre les séjours de deux installations, le transfert annulé gardé dans l'historique (CA-1, CA-3)",
    async ({ page, request }) => {
      // Arrange
      const hull = await installationAvecConnecteur(request, ST04.installations.hull);
      const gatineau = await installationAvecConnecteur(request, ST04.installations.gatineau);
      const champs = { dossier: valeurUnique(ST04.patient.gabaritDossier), nam: valeurUnique(ST04.patient.gabaritNam),
        nom: nomUnique(ST04.patient.nom), prenom: ST04.patient.prenom, naissance: ST04.patient.naissance };
      const visiteHull = valeurUnique(ST04.visite.gabaritNumero);
      const envoyer = (connecteur: string, gabarit: GabaritHl7, autres: Readonly<Record<string, string>>) =>
        envoyerHl7(request, ST04.tenant, connecteur, messageHl7(gabarit, { ...champs, controle: valeurUnique("ST04-######"), ...autres }));
      const { moments, unites } = ST04;
      await envoyer(hull.connecteur, ST04.admission, { visite: visiteHull, unite: unites.urgence.code, moment: moments.admissionHull });
      await envoyer(hull.connecteur, ST04.transfert, { visite: visiteHull, unite: unites.medecine.code, moment: moments.transfert });
      await envoyer(hull.connecteur, ST04.annulationTransfert, { visite: visiteHull, moment: moments.annulation });
      await envoyer(hull.connecteur, ST04.sortie, { visite: visiteHull, moment: moments.sortieHull });
      const admission = await envoyer(gatineau.connecteur, ST04.admission, { visite: valeurUnique(ST04.visite.gabaritNumero),
        unite: unites.urgence.code, moment: moments.admissionGatineau });
      expect(await admission.json()).toMatchObject({ statut: ST04.attendus.traite });
      const patient = await patientDuDossier(request, ST04.tenant, champs.dossier);

      // Act
      await page.goto(`/patients/${patient ?? ""}`);

      // Assert
      const sejourHull = page.getByRole("article", { name: `${hull.code} — ${ST04.installations.hull.nom} · visite ${visiteHull}` });
      await expect(sejourHull).toBeVisible();
      await expect(sejourHull.getByRole("listitem")).toHaveCount(3);
      await expect(sejourHull.getByText(/annulé le/)).toBeVisible();
      await expect(page.getByRole("article", { name: new RegExp(`^${gatineau.code} — `) })).toBeVisible();
      await verifierConformite(page);
    });
});

import { envoyerHl7, installationFixe, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, VM20, type GabaritHl7 } from "../src/donnees";
import { expect, test, type APIRequestContext } from "../src/session";

type Systeme = keyof typeof VM20.connecteurs;

/** Installation fixe et connecteur du système, configurés par l'API (paramétrés, pas codés) comme le fait la pilote. */
async function configurer(request: APIRequestContext, systeme: Systeme): Promise<void> {
  await installationFixe(request, VM20.tenant, { ...VM20.installation, unites: [VM20.unite], connecteur: VM20.connecteurs[systeme] });
}

/** Transmet les messages d'une même visite d'un patient unique ; rend l'identifiant du patient. */
async function transmettre(request: APIRequestContext, systeme: Systeme, gabarits: readonly GabaritHl7[]): Promise<string> {
  const champs = { dossier: valeurUnique(VM20.patient.gabaritDossier), nom: nomUnique(VM20.patient.nom), prenom: VM20.patient.prenom,
    naissance: VM20.patient.naissance, visite: valeurUnique(VM20.patient.gabaritVisite) };
  for (const gabarit of gabarits) {
    const reponse = await envoyerHl7(request, VM20.tenant, VM20.connecteurs[systeme].code,
      messageHl7(gabarit, { ...champs, controle: valeurUnique("VM20-######") }));
    expect(await reponse.json()).toMatchObject({ statut: "TRAITE" });
  }
  return await patientDuDossier(request, VM20.tenant, champs.dossier) ?? "";
}

/** VM-20 — jeux de messages d'eClinibase, Med-Urge et Stat-Urgence (EF-22). */
test.describe(VM20.libelles.suite, () => {
  test(VM20.libelles.medUrge, async ({ page, request }) => {
    // Arrange
    await configurer(request, "medUrge");
    const patient = await transmettre(request, "medUrge", [VM20.inscription]);

    // Act
    await page.goto(`/patients/${patient}`);

    // Assert
    await expect(page.getByText(VM20.attendus.present)).toBeVisible();
    await verifierConformite(page);
  });

  test(VM20.libelles.eClinibase, async ({ page, request }) => {
    // Arrange
    await configurer(request, "eClinibase");
    const patient = await transmettre(request, "eClinibase", [VM20.admission, VM20.annulation]);

    // Act
    await page.goto(`/patients/${patient}`);

    // Assert
    await expect(page.getByText(VM20.attendus.annule)).toBeVisible();
    await verifierConformite(page);
  });
});

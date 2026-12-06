import { expect, test, type APIRequestContext, type Locator, type Page } from "../src/session";
import {
  creerConnecteur, creerUnite, envoyerHl7, installationFixe, nomUnique, uniteDeConsommation, valeurUnique,
} from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, VM07, VM18 } from "../src/donnees";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM18;
const PERIODE = VM07.periode;
const TABLEAU = /^Consommation du /u;

interface Usager { readonly dossier: string; readonly nom: string }

async function exigerTraite(reponse: { json(): Promise<unknown> }, cas: string): Promise<void> {
  const { statut } = (await reponse.json()) as { statut: string };
  if (statut !== VM07.attendus.traite) throw new Error(`${cas} non traité : ${statut}`);
}

/** Administrations de chaque prescripteur (ORC-12), prises dans le jeu VM-07, chacune avec ses identifiants propres. */
async function administrer(request: APIRequestContext, usager: Usager, connecteur: string): Promise<void> {
  for (const prescripteur of VM18.prescripteurs) {
    for (const rang of prescripteur.administrations) {
      const administration = VM07.administrations[rang];
      if (administration === undefined) throw new Error(`Administration ${String(rang)} absente du jeu VM-07`);
      const reponse = await envoyerHl7(request, VM07.tenant, connecteur, messageHl7(VM18.administration, { ...usager,
        prenom: VM07.patient.prenom, naissance: VM07.patient.naissance, moment: administration.moment,
        jour: administration.moment.slice(0, 8), medicament: administration.medicament, quantite: administration.quantite,
        unite: administration.unite, voie: administration.voie, controle: valeurUnique(VM07.gabarits.controle),
        ordonnance: valeurUnique(VM07.gabarits.ordonnance), ordre: valeurUnique(VM07.gabarits.ordre),
        medecin: prescripteur.identifiant, famille: prescripteur.famille, prenomMedecin: prescripteur.prenom }));
      await exigerTraite(reponse, `Administration « ${administration.cas} »`);
    }
  }
}

/** Unité et connecteur propres au tir, comme VM-07 : la population filtrée par l'unité ne contient que l'usager du tir. */
async function preparer(request: APIRequestContext): Promise<string> {
  const installation = await installationFixe(request, VM07.tenant, { ...VM07.installation, unites: [], connecteur: VM07.connecteurAdt });
  const codeUnite = valeurUnique(VM07.unite.gabaritCode);
  await creerUnite(request, VM07.tenant, installation, { code: codeUnite, nom: `${VM07.unite.nom} ${codeUnite}` });
  const connecteur = valeurUnique(VM07.connecteurPharmacie.gabaritCode);
  await creerConnecteur(request, VM07.tenant, { code: connecteur, nom: VM07.connecteurPharmacie.nom,
    systemeSource: VM07.connecteurPharmacie.systemeSource, installationId: installation, typeDossier: VM07.connecteurPharmacie.typeDossier });
  const usager = { dossier: valeurUnique(VM07.patient.gabaritDossier), nom: nomUnique(VM07.patient.nom) };
  await exigerTraite(await envoyerHl7(request, VM07.tenant, VM07.connecteurAdt.code, messageHl7(VM07.admission, { ...usager,
    unite: codeUnite, prenom: VM07.patient.prenom, naissance: VM07.patient.naissance, visite: valeurUnique(VM07.gabarits.visite),
    controle: valeurUnique(VM07.gabarits.controle) })), "Admission");
  await administrer(request, usager, connecteur);
  return uniteDeConsommation(request, VM07.tenant, { installation: VM07.installation.code, unite: codeUnite });
}

function rangee(page: Page, tableau: Locator, entete: string): Locator {
  return tableau.getByRole("row").filter({ has: page.getByRole("rowheader", { name: entete, exact: true }) });
}

/** VM-18 — médecin prescripteur (EF-04, EF-07) : ventilation et filtre de l'écran `/consommation`. */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.ventilation, async ({ page, request }) => {
    // Arrange
    const unite = await preparer(request);

    // Act
    await page.goto(`/consommation?du=${PERIODE.du}&au=${PERIODE.au}&unite=${unite}&regrouperPar=MEDECIN`);

    // Assert
    const tableau = page.getByRole("table", { name: TABLEAU });
    await expect(tableau.getByRole("columnheader", { name: ATTENDUS.axe, exact: true })).toBeVisible();
    for (const ligne of ATTENDUS.lignes) {
      await expect(rangee(page, tableau, ligne.entete).getByRole("cell").nth(ATTENDUS.colonneAdministrations))
        .toHaveText(ligne.administrations);
    }
    await verifierConformite(page);
  });

  test(LIBELLES.filtre, async ({ page, request }) => {
    // Arrange
    const unite = await preparer(request);
    const [retenu, ecarte] = ATTENDUS.lignes;
    const prescripteur = VM18.prescripteurs[0]?.identifiant ?? "";
    await page.goto(`/consommation?du=${PERIODE.du}&au=${PERIODE.au}&unite=${unite}&regrouperPar=MEDECIN`);
    await page.getByText(VM07.attendus.affiner).click();
    await page.getByLabel(ATTENDUS.champ).fill(prescripteur);
    await verifierConformite(page);

    // Act
    await page.getByRole("button", { name: VM07.attendus.afficher }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(`[?&]medecin=${prescripteur}&regrouperPar=MEDECIN&page=1$`, "u"));
    const tableau = page.getByRole("table", { name: TABLEAU });
    await expect(rangee(page, tableau, retenu?.entete ?? "")).toHaveCount(1);
    await expect(rangee(page, tableau, ecarte?.entete ?? "")).toHaveCount(0);
    await verifierConformite(page);
  });
});

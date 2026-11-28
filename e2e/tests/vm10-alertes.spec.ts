import type { Page } from "@playwright/test";
import { expect, test, type APIRequestContext } from "../src/session";
import {
  approuverPremiereVersion, creerAntimicrobien, creerConnecteur, creerCorrespondance, creerPatient, creerRegleDepistage, creerValeur,
  envoyerHl7, placerSousSurveillance, valeurUnique,
} from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, VM04, VM10 } from "../src/donnees";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM10;

/** Jour courant en heure locale : AAAA-MM-JJ (API) et AAAAMMJJ, AAAAMMJJHHMM (HL7). */
function maintenant(): { readonly iso: string; readonly jour: string; readonly moment: string } {
  const instant = new Date();
  const deux = (valeur: number) => String(valeur).padStart(2, "0");
  const annee = String(instant.getFullYear());
  const iso = `${annee}-${deux(instant.getMonth() + 1)}-${deux(instant.getDate())}`;
  const jour = iso.replaceAll("-", "");
  return { iso, jour, moment: `${jour}${deux(instant.getHours())}${deux(instant.getMinutes())}` };
}

/** Jour ISO dans quelques jours (date de report). */
function dansJours(jours: number): string {
  const instant = new Date();
  instant.setDate(instant.getDate() + jours);
  return `${String(instant.getFullYear())}-${String(instant.getMonth() + 1).padStart(2, "0")}-${String(instant.getDate()).padStart(2, "0")}`;
}

/** Texte attendu dont le gabarit nomme la règle ({regle}). */
function nommant(gabarit: string, regle: string): string {
  return gabarit.replace("{regle}", regle);
}

/**
 * Arrange de bout en bout, par l'API : molécule propre au tir placée sous surveillance et traduite depuis GespharX, règle « molécule
 * sous surveillance » approuvée par une autre personne, usager, puis administration RAS^O17 reçue (statut TRAITE). L'alerte émise
 * est de rang 1 et la plus récente : elle est en tête de la première page.
 */
async function alerteEmise(request: APIRequestContext): Promise<{ readonly regle: string; readonly libelle: string }> {
  const jour = maintenant();
  const code = valeurUnique(VM10.antimicrobien.gabaritCode);
  const antimicrobien = await creerAntimicrobien(request, VM10.tenant, { code, libelle: VM10.antimicrobien.libelle, abreviation: code,
    codeAtc: VM10.antimicrobien.codeAtc });
  await placerSousSurveillance(request, VM10.tenant, antimicrobien, jour.iso);
  const cible = { api: request, tenant: VM10.tenant, catalogue: VM10.medicament.catalogueMedicaments };
  const valeur = await creerValeur(cible, code, VM10.antimicrobien.libelle);
  const medicament = valeurUnique(VM10.medicament.gabaritCodeSource);
  await creerCorrespondance(cible, { systemeSource: VM04.connecteur.systemeSource, codeSource: medicament }, valeur);
  const libelle = `${VM10.regle.libelle} ${code}`;
  const regle = await creerRegleDepistage(request, VM10.tenant, { code: valeurUnique(VM10.regle.gabaritCode), libelles: { "fr-CA": libelle },
    strategie: VM10.regle.strategie, parametres: { molecules: code, fenetreJours: VM10.regle.fenetreJours }, priorite: VM10.regle.priorite,
    effetDu: jour.iso, suggestion: { "fr-CA": VM10.regle.suggestion }, delaiRearmementJours: 7 });
  await approuverPremiereVersion(request, VM10.tenant, VM10.approbateur, regle);
  const connecteur = valeurUnique(VM04.connecteur.gabaritCode);
  await creerConnecteur(request, VM04.tenant, { code: connecteur, nom: VM04.connecteur.nom, systemeSource: VM04.connecteur.systemeSource,
    installationId: VM04.connecteur.installationId, typeDossier: VM04.connecteur.typeDossier });
  const patient = await creerPatient(request, VM04.tenant, VM04.patient);
  const reponse = await envoyerHl7(request, VM04.tenant, connecteur, messageHl7(VM04.message, { ...jour,
    controle: valeurUnique(VM04.gabarits.controle), medicament, dossier: patient.valeurs[0] ?? "", nom: patient.nom,
    prenom: VM04.patient.prenom, naissance: VM04.patient.dateNaissance.replaceAll("-", ""),
    ordonnance: valeurUnique(VM04.gabarits.ordonnance), ordre: valeurUnique(VM04.gabarits.ordre) }));
  expect(await reponse.json()).toMatchObject({ statut: ATTENDUS.traite });
  return { regle, libelle };
}

/**
 * Ouvre l'écran des alertes une fois l'alerte de la règle visible : le dépistage passe par la boîte d'envoi, consommée en différé
 * (ADR 0048), et la liste ne se rafraîchit pas d'elle-même ; l'écran est rechargé jusqu'à ce que la ligne paraisse.
 */
async function ouvrirAlertes(page: Page, libelle: string): Promise<void> {
  await expect(async () => {
    await page.goto(ATTENDUS.ecranAlertes);
    await expect(page.getByRole("row").filter({ hasText: libelle })).toBeVisible({ timeout: 3_000 });
  }).toPass({ timeout: 30_000 });
}

/** VM-10 — dépistage et alertes (EF-10, EF-11, EF-23, EF-24) : écran des alertes et écran des règles. */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.alerte, async ({ page, request }) => {
    // Arrange
    const { libelle } = await alerteEmise(request);

    // Act
    await ouvrirAlertes(page, libelle);

    // Assert
    const ligne = page.getByRole("row").filter({ hasText: libelle });
    await expect(ligne).toContainText(ATTENDUS.nouvelle);
    await expect(ligne).toContainText(ATTENDUS.priorite);
    await expect(page.getByRole("status").filter({ hasText: /aujourd'hui/ })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.report, async ({ page, request }) => {
    // Arrange
    const { libelle } = await alerteEmise(request);
    await ouvrirAlertes(page, libelle);
    await page.getByRole("button", { name: nommant(ATTENDUS.boutonReporter, libelle) }).click();
    const modale = page.getByRole("dialog", { name: nommant(ATTENDUS.titreReport, libelle) });
    await expect(modale).toBeVisible();
    await verifierConformite(page);
    await modale.getByLabel(ATTENDUS.champDate).fill(dansJours(VM10.report.joursPlusTard));

    // Act
    await modale.getByRole("button", { name: ATTENDUS.confirmerReport }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect(page.getByRole("row").filter({ hasText: libelle })).toContainText(ATTENDUS.reportee);
    await verifierConformite(page);
  });

  test(LIBELLES.regle, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecranRegles);
    await page.getByRole("button", { name: ATTENDUS.nouvelleRegle }).click();
    const modale = page.getByRole("dialog", { name: ATTENDUS.titreCreation });
    await expect(modale).toBeVisible();

    // Act
    await modale.getByLabel(ATTENDUS.champStrategie).selectOption(VM10.regle.strategie);

    // Assert
    await expect(modale.getByRole("group", { name: ATTENDUS.parametres })).toBeVisible();
    await verifierConformite(page);
  });
});

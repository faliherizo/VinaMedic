import type { Page } from "@playwright/test";
import { expect, test, type APIRequestContext } from "../src/session";
import {
  approuverPremiereVersion, creerAntimicrobien, creerPatient, creerRegleDepistage, placerSousSurveillance, saisirChirurgie, valeurUnique,
} from "../src/api";
import { verifierConformite } from "../src/conformite";
import { VM11 } from "../src/donnees";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM11;

/** Jour courant en heure locale (AAAA-MM-JJ) : les heures de la chirurgie sont celles de l'établissement. */
function aujourdhui(): string {
  const instant = new Date();
  const deux = (valeur: number) => String(valeur).padStart(2, "0");
  return `${String(instant.getFullYear())}-${deux(instant.getMonth() + 1)}-${deux(instant.getDate())}`;
}

/** Jour d'hier en heure locale : « absente » ne se juge qu'à partir du lendemain de la fin (administrations reçues en différé). */
function hier(): string {
  const instant = new Date();
  instant.setDate(instant.getDate() - 1);
  const deux = (valeur: number) => String(valeur).padStart(2, "0");
  return `${String(instant.getFullYear())}-${deux(instant.getMonth() + 1)}-${deux(instant.getDate())}`;
}

/**
 * Arrange de bout en bout, par l'API : molécule de prophylaxie propre au tir placée sous surveillance, règle « moment » approuvée par
 * une autre personne et visant cette molécule et le type de chirurgie, usager, puis chirurgie d'hier saisie sans aucune dose.
 */
async function chirurgieSansProphylaxie(request: APIRequestContext): Promise<{ readonly libelle: string }> {
  const jour = aujourdhui();
  const code = valeurUnique(VM11.antimicrobien.gabaritCode);
  const antimicrobien = await creerAntimicrobien(request, VM11.tenant, { code, libelle: VM11.antimicrobien.libelle, abreviation: code,
    codeAtc: VM11.antimicrobien.codeAtc });
  await placerSousSurveillance(request, VM11.tenant, antimicrobien, jour);
  const libelle = `${VM11.regle.libelle} ${code}`;
  const regle = await creerRegleDepistage(request, VM11.tenant, { code: valeurUnique(VM11.regle.gabaritCode), libelles: { "fr-CA": libelle },
    strategie: VM11.regle.strategie, parametres: { molecules: code, typesChirurgie: VM11.chirurgie.type,
      minutesAvantMax: VM11.regle.minutesAvantMax, fenetreJours: VM11.regle.fenetreJours }, priorite: VM11.regle.priorite,
    effetDu: jour, suggestion: { "fr-CA": VM11.regle.suggestion }, delaiRearmementJours: 7 });
  await approuverPremiereVersion(request, VM11.tenant, VM11.approbateur, regle);
  const patient = await creerPatient(request, VM11.tenant, VM11.patient);
  await saisirChirurgie(request, VM11.tenant, { patientId: patient.id, typeChirurgie: VM11.chirurgie.type,
    incisionLe: `${hier()}T${VM11.chirurgie.incision}`, finLe: `${hier()}T${VM11.chirurgie.fin}` });
  return { libelle };
}

/**
 * Ouvre l'écran des alertes une fois l'alerte de la règle visible : la saisie inscrit l'usager à la boîte d'envoi du dépistage,
 * consommée en différé (ADR 0048), et la liste ne se rafraîchit pas d'elle-même ; l'écran est rechargé jusqu'à ce que la ligne paraisse.
 */
async function ouvrirAlertes(page: Page, libelle: string): Promise<void> {
  await expect(async () => {
    await page.goto(ATTENDUS.ecranAlertes);
    await expect(page.getByRole("row").filter({ hasText: libelle })).toBeVisible({ timeout: 3_000 });
  }).toPass({ timeout: 30_000 });
}

/** VM-11 — antibioprophylaxie chirurgicale (EF-28, DV-2.27) : alerte d'une règle, saisie depuis la fiche, conformité d'une période. */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.absente, async ({ page, request }) => {
    // Arrange
    const { libelle } = await chirurgieSansProphylaxie(request);

    // Act
    await ouvrirAlertes(page, libelle);

    // Assert
    await expect(page.getByRole("row").filter({ hasText: libelle })).toContainText(ATTENDUS.motifAbsente);
    await verifierConformite(page);
  });

  test(LIBELLES.modale, async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, VM11.tenant, VM11.patient);
    await page.goto(`/patients/${patient.id}`);
    const section = page.getByRole("region", { name: ATTENDUS.section });

    // Act
    await section.getByRole("button", { name: ATTENDUS.boutonSaisir }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: ATTENDUS.titreSaisie })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.saisie, async ({ page, request }) => {
    // Arrange
    const jour = aujourdhui();
    const patient = await creerPatient(request, VM11.tenant, VM11.patient);
    await page.goto(`/patients/${patient.id}`);
    const section = page.getByRole("region", { name: ATTENDUS.section });
    await section.getByRole("button", { name: ATTENDUS.boutonSaisir }).click();
    const modale = page.getByRole("dialog", { name: ATTENDUS.titreSaisie });
    await modale.getByLabel(ATTENDUS.champType).selectOption(VM11.chirurgie.type);
    await modale.getByLabel(ATTENDUS.champIncision).fill(`${jour}T${VM11.chirurgie.incision}`);
    await modale.getByLabel(ATTENDUS.champFin).fill(`${jour}T${VM11.chirurgie.fin}`);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.enregistrer }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect(section.getByRole("row").filter({ hasText: VM11.chirurgie.libelleType })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.conformite, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecranAntibioprophylaxie);

    // Act
    await page.getByRole("button", { name: ATTENDUS.boutonAfficher }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: ATTENDUS.statutConformite })).toBeVisible();
    await verifierConformite(page);
  });
});

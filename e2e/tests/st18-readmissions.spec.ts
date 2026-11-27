import { expect, test } from "../src/session";
import { envoyerHl7, installationFixe, nomUnique, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST18 } from "../src/donnees";

/** Jour de sortie propre au tir (une année entière d'écart possible) : les tirs précédents ne faussent pas le détail. */
function jourDeSortie(): Date {
  const decalage = Number(valeurUnique("###")) % 360;
  return new Date(Date.UTC(ST18.anneeSorties, 0, 2 + decalage, 10, 0));
}

const hl7 = (date: Date): string => date.toISOString().slice(0, 16).replace(/[-T:]/g, "");
const jour = (date: Date): string => date.toISOString().slice(0, 10);
const plusJours = (date: Date, jours: number): Date => new Date(date.getTime() + jours * 86_400_000);

/**
 * ST-18 — taux de réadmission (A.4.11) : un patient fictif admis, sorti, puis réadmis 12 jours plus tard (messages ADT du système
 * d'admission) ; l'écran Réadmissions présente le taux et la réadmission, sans renseignement nominatif.
 */
test.describe("ST-18 — réadmissions", () => {
  test("une réadmission à 12 jours figure au détail, avec le taux de l'installation", async ({ page, request }) => {
    // Arrange
    await installationFixe(request, ST18.tenant, { ...ST18.installation, connecteur: ST18.connecteur });
    const sortie = jourDeSortie();
    const champs = { dossier: valeurUnique(ST18.patient.gabaritDossier), nam: valeurUnique(ST18.patient.gabaritNam), nom: nomUnique(ST18.patient.nom),
      prenom: ST18.patient.prenom, naissance: ST18.patient.naissance };
    const visiteIndex = valeurUnique(ST18.gabaritVisite);
    await envoyerHl7(request, ST18.tenant, ST18.connecteur.code, messageHl7(ST18.admission, { ...champs, visite: visiteIndex,
      moment: hl7(plusJours(sortie, -ST18.joursAvantSortie)), controle: valeurUnique("RA-######") }));
    await envoyerHl7(request, ST18.tenant, ST18.connecteur.code, messageHl7(ST18.sortie, { ...champs, visite: visiteIndex, moment: hl7(sortie),
      controle: valeurUnique("RS-######") }));
    await envoyerHl7(request, ST18.tenant, ST18.connecteur.code, messageHl7(ST18.admission, { ...champs, visite: valeurUnique(ST18.gabaritVisite),
      moment: hl7(plusJours(sortie, ST18.joursAvantReadmission)), controle: valeurUnique("RR-######") }));
    await page.goto("/parcours/readmissions");
    await page.getByLabel("Installation").selectOption({ label: `${ST18.installation.code} — ${ST18.installation.nom}` });
    await page.getByLabel("Sortie du").fill(jour(sortie));
    await page.getByLabel("Sortie au").fill(jour(sortie));

    // Act
    await page.getByRole("button", { name: "Calculer le taux" }).click();

    // Assert
    await expect(page.getByRole("row", { name: new RegExp(visiteIndex) })).toContainText(ST18.attendus.ecart);
    await expect(page.getByText(/Taux de réadmission : \d+,\d{2} %/)).toBeVisible();
    await verifierConformite(page);
  });

  test("chaque refus est expliqué et l'écran reste conforme : installation manquante, délai hors bornes (CA-4)", async ({ page, request }) => {
    // Arrange
    await installationFixe(request, ST18.tenant, { ...ST18.installation, connecteur: ST18.connecteur });
    await page.goto("/parcours/readmissions");
    await page.getByRole("button", { name: "Calculer le taux" }).click();
    await expect(page.getByRole("alert")).toBeVisible();
    await verifierConformite(page);
    await page.getByLabel("Installation").selectOption({ label: `${ST18.installation.code} — ${ST18.installation.nom}` });
    await page.getByLabel("Sortie du").fill(`${String(ST18.anneeSorties)}-01-01`);
    await page.getByLabel("Sortie au").fill(`${String(ST18.anneeSorties)}-01-31`);
    await page.getByLabel(/Délai de réadmission/).fill(ST18.delaiHorsBornes);

    // Act
    await page.getByRole("button", { name: "Calculer le taux" }).click();

    // Assert
    await expect(page.getByText(ST18.attendus.delaiRefuse)).toBeVisible();
    await verifierConformite(page);
  });
});

import { expect, test } from "../src/session";
import { creerConnecteur, creerInstallation, creerUnite, envoyerHl7, nomUnique, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, MT08, ST01 } from "../src/donnees";

/**
 * MT-08 a — les adresses désignées pour les messages en exception reçoivent une notification (CA-3) ; sans canal SMTP (pile locale),
 * l'expédition planifiée la marque en échec motivé. La désignation est la même à chaque largeur : le scénario converge.
 */
test.describe("MT-08 a — notifications courriel", () => {
  test("un message HL7 mis en exception prépare une notification par adresse désignée (CA-3)", async ({ page, request }) => {
    // Arrange
    await page.goto("/administration/notifications");
    const champ = page.getByLabel(MT08.libelles.MESSAGE_EN_EXCEPTION);
    await champ.fill(MT08.destinataires.MESSAGE_EN_EXCEPTION.join("\n"));
    await page.getByRole("button", { name: "Enregistrer les destinataires" }).click();
    await expect(page.getByRole("status").filter({ hasText: MT08.attendus.enregistres })).toBeVisible();
    await verifierConformite(page);
    const code = valeurUnique(ST01.connecteur.gabaritCode);
    const installation = await creerInstallation(request, MT08.tenant, valeurUnique(ST01.installation.gabaritCode), ST01.installation.nom);
    await creerUnite(request, MT08.tenant, installation, ST01.unite);
    await creerConnecteur(request, MT08.tenant, { code, nom: ST01.connecteur.nom, systemeSource: ST01.connecteur.systemeSource,
      installationId: installation, typeDossier: ST01.connecteur.typeDossier });

    // Act
    await envoyerHl7(request, MT08.tenant, code, messageHl7(ST01.admission, { controle: valeurUnique("NOT-######"),
      dossier: valeurUnique(ST01.patient.gabaritDossier), visite: valeurUnique(ST01.visite.gabaritNumero), nom: nomUnique(ST01.patient.nom),
      prenom: ST01.patient.prenom, naissance: ST01.patient.naissance, unite: ST01.uniteInconnue }));

    // Assert
    const boite = page.getByRole("table", { name: "Notifications, de la plus récente à la plus ancienne" });
    await expect(async () => {
      await page.reload();
      await expect(boite.getByRole("row").filter({ hasText: MT08.premierDestinataire })
        .filter({ hasText: MT08.libelles.MESSAGE_EN_EXCEPTION }).filter({ hasText: MT08.attendus.motif }).first()).toBeVisible();
    }).toPass({ timeout: 45_000 });
    await expect(champ).toHaveValue([...MT08.destinataires.MESSAGE_EN_EXCEPTION].sort().join("\n"));
    await verifierConformite(page);
  });
});

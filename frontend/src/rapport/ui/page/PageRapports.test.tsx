import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { CONSOMMATION, RapportMemoire } from "../../../test/RapportMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { ModeleRapport, TableauRapport } from "../../domaine/modele/Rapport";

const MODELE: ModeleRapport = { id: "modele-1", code: "CONSO-7J", libelles: { "fr-CA": "Consommation de la semaine", "en-CA": "Weekly use" },
  type: "CONSOMMATION", filtres: { classesAtc: ["J01D"] }, regroupement: "CLASSE_ATC", periode: { joursGlissants: 7 }, version: 0 };
const INTERVENTIONS_JUIN = "/rapports?type=INTERVENTIONS&du=2026-06-01&au=2026-06-30&f.types=DESESCALADE&f.types=ARRET";

function configuration(): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "rapport.executer"];
  return memoire;
}

function rendre(chemin = "/rapports", rapport = new RapportMemoire([MODELE]), langue = "fr-CA") {
  return { rapport, utilisateur: userEvent.setup(), ...rendreRoute(chemin, { rapport, configuration: configuration(), langue }) };
}

/** Chaque état de l'écran pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["à l'ouverture", async () => { const rendu = rendre(); await screen.findByLabelText("Type de rapport"); return rendu; }],
  ["rapport produit", async () => { const rendu = rendre(INTERVENTIONS_JUIN); await screen.findByRole("table"); return rendu; }],
  ["critères refusés", async () => { const rendu = rendre("/rapports?type=&du=2026-06-30&au=2026-06-01"); await screen.findByText(/Choisissez/);
    return rendu; }],
  ["corrélations", async () => { const rendu = rendre("/rapports?type=CORRELATION&du=2026-01-01&au=2026-06-30"); await screen.findByRole("table");
    return rendu; }],
  ["filtre recherché, mesure choisie", async () => {
    const rendu = rendre("/rapports?type=CORRELATION&du=2026-01-01&au=2026-06-30");
    await rendu.utilisateur.selectOptions(await screen.findByLabelText("Mesure tracée"), "joursPresence");
    return rendu;
  }],
  ["rapport préconfiguré exécuté", async () => { const rendu = rendre("/rapports?modele=modele-1"); await screen.findByRole("table");
    return rendu; }],
  ["export refusé", async () => {
    const rapport = new RapportMemoire();
    rapport.estExportEnPanne = true;
    const rendu = rendre(INTERVENTIONS_JUIN, rapport);
    await rendu.utilisateur.click(await screen.findByRole("button", { name: "Exporter en PDF" }));
    await screen.findByRole("alert");
    return rendu;
  }],
];

describe("rapports (VM-15, EF-04 à EF-07)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const constat = await violations(container);

    // Assert
    expect(constat).toEqual([]);
  });

  it("compose un rapport ad hoc à filtres multiples et porte ses critères dans l'adresse", async () => {
    // Arrange
    const { utilisateur, rapport, routeur } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Type de rapport"), "INTERVENTIONS");
    await utilisateur.clear(screen.getByLabelText("Du"));
    await utilisateur.type(screen.getByLabelText("Du"), "2026-06-01");
    await utilisateur.clear(screen.getByLabelText("Au"));
    await utilisateur.type(screen.getByLabelText("Au"), "2026-06-30");
    await utilisateur.click(await screen.findByRole("checkbox", { name: "Désescalade" }));
    await utilisateur.click(screen.getByRole("checkbox", { name: "Arrêt du traitement" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Produire le rapport" }));

    // Assert
    expect(await screen.findByText("3 lignes.")).toBeInTheDocument();
    expect(rapport.executions.at(-1)).toEqual({ type: "INTERVENTIONS", du: "2026-06-01", au: "2026-06-30",
      filtres: { types: ["DESESCALADE", "ARRET"] }, regroupement: "TYPE_RESULTAT" });
    expect(new URLSearchParams(routeur.state.location.search).getAll("f.types")).toEqual(["DESESCALADE", "ARRET"]);
  });

  it("affiche le graphique et le tableau libellés, nombres formatés et non calculables dits", async () => {
    // Act
    rendre("/rapports?type=CONSOMMATION&du=2026-06-01&au=2026-06-30");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Rapport : Consommation des antimicrobiens" });
    expect(within(tableau).getByRole("columnheader", { name: "DOT / 1 000 jours-présence" })).toBeInTheDocument();
    expect(within(tableau).getByText("Non calculable")).toBeInTheDocument();
    const graphique = screen.getByRole("figure", { name: "DDD — les plus grandes valeurs" });
    expect(within(graphique).getByText("Amoxicilline")).toBeInTheDocument();
    expect(within(graphique).getByText("12,35")).toBeInTheDocument();
  });

  it("présente les corrélations immédiates et décalées avec leurs coefficients, leurs points et le rappel de causalité (EF-27, VM-16b)", async () => {
    // Act
    rendre("/rapports?type=CORRELATION&du=2026-01-01&au=2026-06-30&regroupement=INSTALLATION_TRIMESTRE");

    // Assert
    expect(await screen.findByText(/consommation et résistance \(r de Pearson\) : 0,82 sur 12 points/)).toBeInTheDocument();
    expect(screen.getByText(/consommation et événements \(r de Pearson\) : Non calculable sur 2 points/)).toBeInTheDocument();
    expect(screen.getByText(/période précédente et la résistance \(r de Pearson, décalage d'une période\) : 0,64 sur 10 points/))
      .toBeInTheDocument();
    expect(screen.getByText(/période précédente et les événements .* : Non calculable sur 1 point$/)).toBeInTheDocument();
    expect(screen.getByText(/pas une causalité/)).toBeInTheDocument();
    expect(screen.getByRole("columnheader", { name: "Événements / 10 000 jours-présence" })).toBeInTheDocument();
  });

  it("libelle le rapport dans la langue de la personne", async () => {
    // Act
    rendre("/rapports?type=INTERVENTIONS&du=2026-06-01&au=2026-06-30", new RapportMemoire(), "en-CA");

    // Assert
    expect(await screen.findByRole("table", { name: "Report: Interventions and follow-up" })).toBeInTheDocument();
    expect(screen.getByRole("columnheader", { name: "Outcome" })).toBeInTheDocument();
  });

  it("refuse de produire un rapport sans type choisi", async () => {
    // Arrange
    const { utilisateur, rapport } = rendre();
    await screen.findByLabelText("Type de rapport");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Produire le rapport" }));

    // Assert
    expect(await screen.findByText("Choisissez un type de rapport.")).toBeInTheDocument();
    expect(rapport.executions).toEqual([]);
  });

  it("refuse avant tout appel un type absent et une période inversée", async () => {
    // Act
    const { rapport } = rendre("/rapports?type=&du=2026-06-30&au=2026-06-01");

    // Assert
    expect(await screen.findByText("Choisissez un type de rapport.")).toBeInTheDocument();
    expect(screen.getByText(/la fin est égale ou postérieure au début/)).toBeInTheDocument();
    expect(screen.getByLabelText("Type de rapport")).toHaveAttribute("aria-invalid", "true");
    expect(rapport.executions).toEqual([]);
  });

  it("nomme sous les filtres le refus du serveur", async () => {
    // Act
    rendre("/rapports?type=INTERVENTIONS&du=2026-06-01&au=2026-06-30&f.regles=R1");

    // Assert
    expect(await screen.findByText("Un filtre n'est pas admis par ce type de rapport.")).toBeInTheDocument();
  });

  it("nomme sous le filtre un organisme refusé par le serveur", async () => {
    // Act
    rendre("/rapports?type=RESISTANCE&du=2026-06-01&au=2026-06-30&f.organismes=pas-un-uuid");

    // Assert
    expect(await screen.findByText("Identifiant d'organisme invalide.")).toBeInTheDocument();
    expect(screen.getByRole("group", { name: "Organismes" })).toHaveAccessibleDescription("Identifiant d'organisme invalide.");
    expect(await screen.findByRole("checkbox", { name: "pas-un-uuid" })).toBeChecked();
  });

  it("montre le tableau sans graphique quand aucune mesure n'est calculable", async () => {
    // Arrange
    const rapport = new RapportMemoire();
    rapport.tableaux = { CONSOMMATION: { ...CONSOMMATION, lignes: [["Amoxicilline", "", ""]] } };

    // Act
    rendre("/rapports?type=CONSOMMATION&du=2026-06-01&au=2026-06-30", rapport);

    // Assert
    expect(await screen.findByRole("table")).toBeInTheDocument();
    expect(screen.queryByRole("figure")).not.toBeInTheDocument();
  });

  it("annonce un rapport trop volumineux", async () => {
    // Arrange
    const rapport = new RapportMemoire();
    rapport.estEnPanne = true;

    // Act
    rendre(INTERVENTIONS_JUIN, rapport);

    // Assert
    expect(await screen.findByText(/plus de 2 000 lignes/)).toBeInTheDocument();
  });

  it("annonce un rapport sans ligne, sans graphique ni export", async () => {
    // Act
    rendre("/rapports?type=ALERTES&du=2026-06-01&au=2026-06-30");

    // Assert
    expect(await screen.findByText("Aucune ligne pour ces critères.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Exporter en CSV" })).not.toBeInTheDocument();
  });

  it("exporte le rapport affiché dans chaque format", async () => {
    // Arrange
    const { utilisateur, rapport } = rendre(INTERVENTIONS_JUIN);
    await utilisateur.click(await screen.findByRole("button", { name: "Exporter en CSV" }));
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en Excel" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en PDF" }));

    // Assert
    expect(rapport.exports.map((exportation) => exportation.format)).toEqual(["csv", "xlsx", "pdf"]);
    expect(rapport.exports[0]?.criteres.filtres).toEqual({ types: ["DESESCALADE", "ARRET"] });
  });

  it("exécute un rapport préconfiguré et l'exporte par son identifiant, la période résolue par le serveur (VM-15b)", async () => {
    // Arrange
    const { utilisateur, rapport, routeur } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Rapport préconfiguré"), "modele-1");
    await utilisateur.click(screen.getByRole("button", { name: "Exécuter le rapport" }));
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en Excel" }));

    // Assert
    expect(routeur.state.location.search).toBe("?modele=modele-1");
    expect(rapport.exportsModele).toEqual([{ id: "modele-1", format: "xlsx" }]);
    expect(rapport.exports).toEqual([]);
  });

  it("propose le libellé anglais d'un rapport préconfigué", async () => {
    // Act
    rendre("/rapports", new RapportMemoire([MODELE]), "en-CA");

    // Assert
    expect(await screen.findByRole("option", { name: "Weekly use" })).toBeInTheDocument();
  });

  it("annonce une liste de rapports préconfigurés indisponible", async () => {
    // Arrange
    const rapport = new RapportMemoire();
    rapport.estEnPanne = true;

    // Act
    rendre("/rapports", rapport);

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("alert")).toHaveLength(2); });
    expect(screen.queryByLabelText("Rapport préconfiguré")).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Type de rapport")).not.toBeInTheDocument();
  });

  it("pagine un long rapport par dix lignes", async () => {
    // Arrange
    const long: TableauRapport = { ...CONSOMMATION, lignes: Array.from({ length: 12 }, (_, rang) => [`M${String(rang)}`, String(rang), "1"]) };
    const rapport = new RapportMemoire();
    rapport.tableaux = { CONSOMMATION: long };
    const { utilisateur } = rendre("/rapports?type=CONSOMMATION&du=2026-06-01&au=2026-06-30", rapport);
    const tableau = await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(within(tableau).getAllByRole("row")).toHaveLength(3);
    expect(screen.getByText("Page 2 sur 2")).toBeInTheDocument();
  });

  it("change les filtres proposés avec le type choisi", async () => {
    // Arrange
    const { utilisateur } = rendre(INTERVENTIONS_JUIN);
    const filtre = await screen.findByRole("group", { name: "Types d'intervention" });

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Type de rapport"), "ALERTES");

    // Assert
    expect(filtre).not.toBeInTheDocument();
    expect(await screen.findByRole("checkbox", { name: "Durée de traitement" })).not.toBeChecked();
    expect(screen.getByLabelText("Regroupement")).toHaveValue("REGLE");
  });

  it("recherche parmi les valeurs d'un long filtre en masquant les autres (VM-15b)", async () => {
    // Arrange
    const { utilisateur } = rendre(INTERVENTIONS_JUIN);
    const recherche = await screen.findByLabelText("Rechercher : Types d'intervention");

    // Act
    await utilisateur.type(recherche, "dose");

    // Assert
    expect(screen.getByText("1 sur 9 affichée")).toBeInTheDocument();
    expect(screen.getByRole("checkbox", { name: "Ajustement de dose" })).toBeVisible();
    expect(screen.queryByRole("checkbox", { name: "Désescalade" })).not.toBeInTheDocument();
  });

  it("garde soumise une valeur cochée masquée par la recherche (VM-15b)", async () => {
    // Arrange
    const { utilisateur, rapport } = rendre(INTERVENTIONS_JUIN);
    await utilisateur.type(await screen.findByLabelText("Rechercher : Types d'intervention"), "dose");
    await utilisateur.click(screen.getByRole("checkbox", { name: "Ajustement de dose" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Produire le rapport" }));

    // Assert
    await waitFor(() => { expect(rapport.executions.at(-1)?.filtres).toEqual({ types: ["DESESCALADE", "ARRET", "DOSE"] }); });
  });

  it("annonce les valeurs d'un filtre indisponibles (VM-15b)", async () => {
    // Arrange
    const rapport = new RapportMemoire();
    rapport.valeurs = {};

    // Act
    rendre(INTERVENTIONS_JUIN, rapport);

    // Assert
    expect(await within(await screen.findByRole("group", { name: "Types d'intervention" })).findByRole("alert")).toBeInTheDocument();
  });

  it("dit qu'un filtre ne propose encore aucune valeur (VM-15b)", async () => {
    // Act
    rendre("/rapports?type=CONSOMMATION&du=2026-06-01&au=2026-06-30");

    // Assert
    expect(await within(await screen.findByRole("group", { name: "Unités de soins" })).findByText("Aucune valeur n'est encore proposée pour ce filtre."))
      .toBeInTheDocument();
  });

  it("trace la mesure choisie parmi celles du tableau (VM-15b)", async () => {
    // Arrange
    const { utilisateur } = rendre("/rapports?type=CORRELATION&du=2026-01-01&au=2026-06-30");

    // Act
    await utilisateur.selectOptions(await screen.findByLabelText("Mesure tracée"), "pourcentageResistant");

    // Assert
    expect(screen.getByRole("figure", { name: "% résistant — les plus grandes valeurs" })).toBeInTheDocument();
  });

  it("ne propose pas de choix de mesure pour une seule colonne numérique", async () => {
    // Act
    rendre(INTERVENTIONS_JUIN);

    // Assert
    expect(await screen.findByRole("figure")).toBeInTheDocument();
    expect(screen.queryByLabelText("Mesure tracée")).not.toBeInTheDocument();
  });
});

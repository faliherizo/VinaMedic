import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MicrobiologieMemoire } from "../../../test/MicrobiologieMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { AntibiogrammeCumule, CaseCumulee, OptionsCumul } from "../../domaine/modele/AntibiogrammeCumule";
import { periodeParDefaut } from "../../domaine/regle/filtresCumul";

const CHEMIN = "/microbiologie/antibiogramme-cumule";
const PERIODE = "?du=2026-01-01&au=2026-06-30";
const PERMISSIONS_CUMUL = ["microbiologie.cumul.lire", "microbiologie.cumul.exporter", "microbiologie.cumul.parametrer"];
const BRUNO = { auteur: "Dre Brigitte Roy", modifieLe: "2026-11-10T14:00:00Z" };

function cas(organismeId: string, antimicrobien: string, autres: Partial<CaseCumulee> = {}): CaseCumulee {
  return { organismeId, antimicrobien, testes: 5, sensibles: 3, intermediaires: 1, resistants: 1, pourcentageSensible: 60,
    sousSeuil: false, ...autres };
}

/** Jeu de référence de la conception (VM-14 §6), seuil 3. */
const REMPLI: AntibiogrammeCumule = {
  du: "2026-01-01", au: "2026-06-30", seuilMinimal: 3, versionParametres: 1, premiersIsolats: 6,
  organismes: [{ id: "ecoli", code: "ECOLI", libelles: { "fr-CA": "Escherichia coli" }, isolats: 5 },
    { id: "saur", code: null, libelles: {}, isolats: 1 }],
  antimicrobiens: [{ code: "CEFTRI", abreviation: "CRO", libelles: { "fr-CA": "Ceftriaxone", "en-CA": "Ceftriaxone" }, classeAtc: "J01DD" },
    { code: "MERO", abreviation: null, libelles: { "fr-CA": "Méropénem" }, classeAtc: null },
    { code: "VANCO", abreviation: "VAN", libelles: { "fr-CA": "Vancomycine" }, classeAtc: "J01XA" }],
  cases: [cas("ecoli", "CEFTRI"), cas("ecoli", "MERO", { testes: 3, sensibles: 3, intermediaires: 0, resistants: 0, pourcentageSensible: 66.67 }),
    cas("saur", "VANCO", { testes: 1, sensibles: 1, intermediaires: 0, resistants: 0, pourcentageSensible: null, sousSeuil: true })],
};
const SOUS_LE_SEUIL: AntibiogrammeCumule = { ...REMPLI, seuilMinimal: 30,
  cases: REMPLI.cases.map((case_) => ({ ...case_, pourcentageSensible: null, sousSeuil: true })) };
const OPTIONS: OptionsCumul = {
  installations: [{ id: "i-1", nom: "Hôpital de Sept-Îles" }],
  unites: [{ id: "u-1", installationId: "i-1", nom: "Médecine 4N" }, { id: "u-2", installationId: "i-9", nom: "Unité orpheline" }],
  typesSpecimen: [{ id: "s-sang", code: "SANG", libelles: { "fr-CA": "Sang" } }, { id: "s-erv", code: "ERV", libelles: {} }],
  organismes: [{ id: "ecoli", code: "ECOLI", libelles: { "fr-CA": "Escherichia coli" } }],
  antimicrobiens: [{ code: "MERO", abreviation: null, libelles: { "fr-CA": "Méropénem" }, classeAtc: "J01DH" }],
  classesAtc: ["J01DH"],
};

/** Neuf unités : la liste dépasse le seuil de recherche (VM-14b). */
const NEUF_UNITES: OptionsCumul = { ...OPTIONS, unites: ["Urgence", "Médecine 4N", "Médecine 5S", "Chirurgie", "Soins intensifs",
  "Pédiatrie", "Obstétrique", "Hémodialyse", "Gériatrie"].map((nom, rang) => ({ id: `u-${String(rang)}`, installationId: "i-1", nom })) };

function avecNeufUnites(): MicrobiologieMemoire {
  const memoire = microbiologie();
  memoire.options = NEUF_UNITES;
  return memoire;
}

function configuration(permissions: readonly string[] = [...TOUTES_PERMISSIONS, ...PERMISSIONS_CUMUL]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = permissions;
  return memoire;
}

function microbiologie(cumul: AntibiogrammeCumule = REMPLI): MicrobiologieMemoire {
  const memoire = new MicrobiologieMemoire();
  memoire.cumul = cumul;
  memoire.options = OPTIONS;
  memoire.parametres = { seuilMinimal: 3, specimensDepistage: [], version: 1, specimens: OPTIONS.typesSpecimen };
  return memoire;
}

function rendre(memoire = microbiologie(), recherche = PERIODE, options: { langue?: string; permissions?: readonly string[] } = {}) {
  return { microbiologie: memoire, ...rendreRoute(`${CHEMIN}${recherche}`, { microbiologie: memoire, langue: options.langue ?? "fr-CA",
    configuration: configuration(options.permissions) }) };
}

function tableau(): Promise<HTMLElement> {
  return screen.findByRole("table", { name: /^Antibiogramme cumulé du / });
}

/** Rangée du tableau par son rang (en-têtes compris) ; échoue si elle manque. */
function ligne(lignes: readonly HTMLElement[], rang: number): HTMLElement {
  const trouvee = lignes[rang];
  if (trouvee === undefined) throw new Error(`Rangée ${String(rang)} absente`);
  return trouvee;
}

function refus400(): MicrobiologieMemoire {
  const memoire = microbiologie();
  memoire.refusDuCalcul = new ErreurApi(400, "commun.validation.invalide", [{ champ: "au", code: "microbiologie.cumul.periode-invalide" },
    { champ: "organisme", code: "microbiologie.cumul.trop-de-valeurs" }, { champ: "format", code: "code.inconnu" }]);
  return memoire;
}

function refus422(): MicrobiologieMemoire {
  const memoire = microbiologie();
  memoire.refusDuCalcul = new ErreurApi(422, "microbiologie.cumul.perimetre-trop-large");
  return memoire;
}

function enAttente(): MicrobiologieMemoire {
  const memoire = microbiologie();
  memoire.calculerAntibiogrammeCumule = () => new Promise(() => undefined);
  return memoire;
}

async function ouvrirParametres(memoire = microbiologie()) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(memoire);
  await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
  return { utilisateur, ...rendu, modale: await screen.findByRole("dialog") };
}

async function conflitDeParametres() {
  const ouverte = await ouvrirParametres();
  ouverte.microbiologie.definirParAutrui({ seuilMinimal: 10, specimensDepistage: ["s-erv"] }, BRUNO);
  await ouverte.utilisateur.click(within(ouverte.modale).getByRole("button", { name: "Enregistrer les paramètres" }));
  await within(ouverte.modale).findByRole("button", { name: "Recharger la version courante" });
  return ouverte;
}

/** Chaque état de l'écran, atteint par l'utilisateur, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["chargement", async () => { const rendu = rendre(enAttente()); await screen.findByText("Chargement…"); return rendu; }],
  ["rempli", async () => { const rendu = rendre(); await tableau(); return rendu; }],
  ["sous le seuil", async () => { const rendu = rendre(microbiologie(SOUS_LE_SEUIL)); await screen.findAllByText("Moins de 30 isolats"); return rendu; }],
  ["vide", async () => { const rendu = rendre(new MicrobiologieMemoire()); await screen.findByText(/Aucun isolat dans ce périmètre/); return rendu; }],
  ["filtres dépliés", async () => {
    const rendu = rendre(microbiologie(), `${PERIODE}&organisme=ecoli`);
    await screen.findByRole("checkbox", { name: "Escherichia coli" });
    return rendu;
  }],
  ["erreur : filtres refusés", async () => { const rendu = rendre(refus400()); await screen.findByText(/Le calcul est refusé/); return rendu; }],
  ["erreur : périmètre trop large", async () => { const rendu = rendre(refus422()); await screen.findByText(/périmètre est trop large/); return rendu; }],
  ["recherche dans une longue liste", async () => {
    const rendu = rendre(avecNeufUnites(), `${PERIODE}&unite=u-0`);
    await userEvent.setup().type(await screen.findByLabelText("Rechercher : Unités (au prélèvement)"), "medecine");
    await screen.findByText("2 sur 9 affichées");
    return rendu;
  }],
  ["modale des paramètres", () => ouvrirParametres()],
  ["conflit de version des paramètres", conflitDeParametres],
];

describe("PageAntibiogrammeCumule", () => {
  it.each(ETATS)("n'a aucune violation d'accessibilité : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const releve = await violations(container);

    // Assert
    expect(releve).toEqual([]);
  });

  it("propose les douze derniers mois complets et les inscrit dans l'URL quand la période manque", async () => {
    // Arrange
    const attendue = periodeParDefaut(new Date());

    // Act
    const { routeur, microbiologie: memoire } = rendre(microbiologie(), "?organisme=ecoli");

    // Assert
    await tableau();
    expect(routeur.state.location.search).toBe(`?du=${attendue.du}&au=${attendue.au}&organisme=ecoli`);
    expect(memoire.calculs.at(-1)).toMatchObject({ ...attendue, organisme: ["ecoli"] });
  });

  it("rejoue le calcul de l'URL, valeurs multiples comprises, et coche les valeurs choisies (EF-04)", async () => {
    // Act
    const { microbiologie: memoire } = rendre(microbiologie(), `${PERIODE}&unite=u-1&unite=u-2&classeAtc=J01DH`);

    // Assert
    expect(await screen.findByRole("checkbox", { name: "Hôpital de Sept-Îles — Médecine 4N" })).toBeChecked();
    expect(screen.getByRole("checkbox", { name: "Unité orpheline" })).toBeChecked();
    expect(screen.getByRole("checkbox", { name: "J01DH" })).toBeChecked();
    expect(screen.getByRole("checkbox", { name: "Escherichia coli" })).not.toBeChecked();
    expect(screen.getByLabelText("Du")).toHaveValue("2026-01-01");
    expect(memoire.calculs).toEqual([{ du: "2026-01-01", au: "2026-06-30", installation: [], unite: ["u-1", "u-2"], typeSpecimen: [],
      organisme: [], antimicrobien: [], classeAtc: ["J01DH"] }]);
  });

  it("inscrit les filtres soumis dans l'URL et recalcule", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur, microbiologie: memoire } = rendre();
    await tableau();
    await utilisateur.click(screen.getByText("Préciser le périmètre (0 filtre actif)"));
    await utilisateur.click(screen.getByRole("checkbox", { name: "Sang" }));
    await utilisateur.click(screen.getByRole("checkbox", { name: "Méropénem (MERO)" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Calculer l'antibiogramme cumulé" }));

    // Assert
    await waitFor(() => { expect(routeur.state.location.search).toBe(`${PERIODE}&typeSpecimen=s-sang&antimicrobien=MERO`); });
    await waitFor(() => { expect(memoire.calculs.at(-1)).toMatchObject({ typeSpecimen: ["s-sang"], antimicrobien: ["MERO"] }); });
    expect(screen.getByText("Préciser le périmètre (2 filtres actifs)")).toBeInTheDocument();
  });

  it("présente organisme × antibiotique : % S et isolats testés, mention sous le seuil, molécule non testée", async () => {
    // Act
    rendre();

    // Assert
    const lignes = within(await tableau()).getAllByRole("row");
    expect(within(ligne(lignes, 0)).getAllByRole("columnheader").map((entete) => entete.textContent))
      .toEqual(["Organisme", "CROCeftriaxoneClasse J01DD", "MEROMéropénem", "VANVancomycineClasse J01XA"]);
    expect(within(ligne(lignes, 1)).getByRole("rowheader")).toHaveTextContent("Escherichia coli5 premiers isolats");
    expect(within(ligne(lignes, 1)).getAllByRole("cell").map((cellule) => cellule.textContent.replace(/\s/gu, " ")))
      .toEqual(["60 % sensibles5 isolats testés", "66,67 % sensibles3 isolats testés", "Non testé"]);
    expect(within(ligne(lignes, 2)).getByRole("rowheader")).toHaveTextContent("Organisme retiré du catalogue1 premier isolat");
    expect(within(ligne(lignes, 2)).getAllByRole("cell").map((cellule) => cellule.textContent))
      .toEqual(["Non testé", "Non testé", "Moins de 3 isolats1 isolat testé"]);
  });

  it("rappelle le seuil et la règle du premier isolat au-dessus du tableau, région défilante focalisable", async () => {
    // Act
    rendre();

    // Assert
    const region = await screen.findByRole("region", { name: /^Antibiogramme cumulé du / });
    expect(region).toHaveAttribute("tabindex", "0");
    expect(screen.getByText(/Seuil minimal : 3 isolats testés/)).toBeInTheDocument();
    expect(screen.getByText(/Règle du premier isolat \(CLSI M39\)/)).toBeInTheDocument();
    expect(screen.getByText(/: 6 premiers isolats\.$/)).toBeInTheDocument();
  });

  it("formate le pourcentage selon la langue (en-CA)", async () => {
    // Act
    rendre(microbiologie(), PERIODE, { langue: "en-CA" });

    // Assert
    expect(await screen.findByText("66.67% susceptible")).toBeInTheDocument();
    expect(screen.getByText("Fewer than 3 isolates")).toBeInTheDocument();
  });

  it("nomme chaque filtre refusé et dit quoi corriger (400)", async () => {
    // Act
    rendre(refus400());

    // Assert
    const alerte = await screen.findByRole("alert");
    expect(within(alerte).getAllByRole("listitem").map((element) => element.textContent)).toEqual([
      "Au : La date de fin doit être égale ou postérieure à la date de début.", "Organismes : Choisissez au plus 50 valeurs dans ce filtre.",
      "format : Certaines valeurs sont invalides."]);
    expect(screen.getByLabelText("Au")).toHaveAttribute("aria-invalid", "true");
    expect(await screen.findByRole("group", { name: "Organismes" })).toHaveAccessibleDescription("Choisissez au plus 50 valeurs dans ce filtre.");
  });

  it.each([
    [refus422(), "Le périmètre est trop large pour le filtre d'unités"],
    [(() => { const memoire = microbiologie(); memoire.refusDuCalcul = new ErreurApi(400, "commun.validation.invalide"); return memoire; })(),
      "Certaines valeurs sont invalides."],
  ])("traduit un refus sans filtre nommé depuis son code", async (memoire, attendu) => {
    // Act
    rendre(memoire);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent(attendu);
  });

  it("exporte le calcul affiché en CSV, mêmes filtres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { microbiologie: memoire } = rendre(microbiologie(), `${PERIODE}&organisme=ecoli`);
    await tableau();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter CSV" }));

    // Assert
    await waitFor(() => { expect(memoire.exports).toEqual([{ format: "csv", filtres: expect.objectContaining({ du: "2026-01-01",
      au: "2026-06-30", organisme: ["ecoli"] }) as unknown }]); });
  });

  it("annonce un export refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = microbiologie();
    memoire.exporterAntibiogrammeCumule = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendre(memoire);
    await tableau();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter Excel" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("ne propose ni export ni paramètres sans leur permission, mais garde le menu avec la lecture", async () => {
    // Act
    rendre(microbiologie(), PERIODE, { permissions: [...TOUTES_PERMISSIONS, "microbiologie.cumul.lire"] });

    // Assert
    await tableau();
    expect(screen.getByRole("link", { name: "Antibiogramme cumulé" })).toHaveAttribute("href", CHEMIN);
    expect(screen.queryByRole("button", { name: "Exporter CSV" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Paramètres" })).not.toBeInTheDocument();
  });

  it("retire l'entrée de menu sans la permission de lecture", async () => {
    // Act
    rendre(microbiologie(), PERIODE, { permissions: TOUTES_PERMISSIONS });

    // Assert
    expect(await screen.findByRole("link", { name: "Recherche patient" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Antibiogramme cumulé" })).not.toBeInTheDocument();
  });

  it("annonce des options ou des paramètres illisibles", async () => {
    // Arrange
    const memoire = microbiologie();
    memoire.lireOptionsCumul = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    memoire.lireParametresCumul = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendre(memoire, `${PERIODE}&organisme=ecoli`);

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("alert")).toHaveLength(2); });
    expect(screen.getByRole("button", { name: "Paramètres" })).toBeDisabled();
  });

  it("dit qu'un filtre n'a aucune valeur proposée", async () => {
    // Arrange
    const memoire = microbiologie();
    memoire.options = { ...OPTIONS, classesAtc: [] };

    // Act
    rendre(memoire, `${PERIODE}&organisme=ecoli`);

    // Assert
    expect(within(await screen.findByRole("group", { name: "Classes ATC" })).getByText("Aucune valeur proposée.")).toBeInTheDocument();
  });

  it("enregistre le seuil et les spécimens de dépistage sur la version lue, puis recalcule", async () => {
    // Arrange
    const { utilisateur, modale, microbiologie: memoire } = await ouvrirParametres();
    await utilisateur.clear(within(modale).getByLabelText("Seuil minimal d'isolats testés"));
    await utilisateur.type(within(modale).getByLabelText("Seuil minimal d'isolats testés"), "5");
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "ERV" }));
    const calculs = memoire.calculs.length;

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(memoire.parametres).toMatchObject({ seuilMinimal: 5, specimensDepistage: ["s-erv"], version: 2 });
    await waitFor(() => { expect(memoire.calculs.length).toBeGreaterThan(calculs); });
  });

  it("refuse un seuil hors bornes sous son champ", async () => {
    // Arrange
    const { utilisateur, modale } = await ouvrirParametres();
    await utilisateur.clear(within(modale).getByLabelText("Seuil minimal d'isolats testés"));
    await utilisateur.type(within(modale).getByLabelText("Seuil minimal d'isolats testés"), "1001");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale).findByText("Saisissez un nombre entier de 1 à 1 000.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Seuil minimal d'isolats testés")).toHaveAttribute("aria-invalid", "true");
  });

  it("nomme l'auteur d'une version concurrente, puis recharge la version courante sans effacer la saisie (ADR 0040)", async () => {
    // Arrange
    const { utilisateur, modale } = await conflitDeParametres();
    expect(within(modale).getByRole("alert")).toHaveTextContent("Dre Brigitte Roy");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale).findByText("Version courante : seuil 10, 1 type de spécimen de dépistage.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Seuil minimal d'isolats testés")).toHaveValue(3);
  });

  it("enregistre sur la version rechargée après un conflit", async () => {
    // Arrange
    const { utilisateur, modale, microbiologie: memoire } = await conflitDeParametres();
    await utilisateur.click(within(modale).getByRole("button", { name: "Recharger la version courante" }));
    await within(modale).findByText("Version courante : seuil 10, 1 type de spécimen de dépistage.");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(memoire.parametres).toMatchObject({ seuilMinimal: 3, specimensDepistage: [], version: 3 });
  });

  it("annonce un rechargement refusé", async () => {
    // Arrange
    const { utilisateur, modale, microbiologie: memoire } = await conflitDeParametres();
    memoire.lireParametresCumul = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => { expect(within(modale).getAllByRole("alert")).toHaveLength(2); });
  });

  it("dit qu'aucun type de spécimen n'est au catalogue, et nomme un refus des spécimens", async () => {
    // Arrange
    const memoire = microbiologie();
    memoire.parametres = { ...memoire.parametres, specimens: [] };
    memoire.definirParametresCumul = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "specimensDepistage", code: "microbiologie.cumul.specimen-inconnu" }]));
    const { utilisateur, modale } = await ouvrirParametres(memoire);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    const groupe = within(modale).getByRole("group", { name: "Types de spécimen de dépistage" });
    expect(within(groupe).getByText("Aucun type de spécimen au catalogue du laboratoire.")).toBeInTheDocument();
    expect(await within(groupe).findByText(/n'est pas au catalogue des spécimens/)).toBeInTheDocument();
  });

  it("ferme la modale des paramètres", async () => {
    // Arrange
    const { utilisateur, modale } = await ouvrirParametres();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
  it("masque les valeurs qui ne correspondent pas, sans tenir compte des accents ni de la casse (VM-14b)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(avecNeufUnites(), `${PERIODE}&unite=u-0`);

    // Act
    await utilisateur.type(await screen.findByLabelText("Rechercher : Unités (au prélèvement)"), "MÉDECINE");

    // Assert
    expect(screen.getByRole("checkbox", { name: "Hôpital de Sept-Îles — Médecine 5S" })).toBeVisible();
    expect(screen.queryByRole("checkbox", { name: "Hôpital de Sept-Îles — Urgence" })).not.toBeInTheDocument();
  });

  it("soumet une case cochée que la recherche masque (VM-14b)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre(avecNeufUnites(), `${PERIODE}&unite=u-0`);
    await utilisateur.type(await screen.findByLabelText("Rechercher : Unités (au prélèvement)"), "medecine");
    await utilisateur.click(screen.getByRole("checkbox", { name: "Hôpital de Sept-Îles — Médecine 5S" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Calculer l'antibiogramme cumulé" }));

    // Assert
    await waitFor(() => { expect(routeur.state.location.search).toBe(`${PERIODE}&unite=u-0&unite=u-2`); });
  });

  it("ne propose pas de recherche dans une courte liste", async () => {
    // Act
    rendre(microbiologie(), `${PERIODE}&unite=u-1`);

    // Assert
    await screen.findByRole("checkbox", { name: "Hôpital de Sept-Îles — Médecine 4N" });
    expect(screen.queryByLabelText("Rechercher : Unités (au prélèvement)")).not.toBeInTheDocument();
  });

  it("annonce une seule valeur affichée au singulier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(avecNeufUnites(), `${PERIODE}&unite=u-0`);

    // Act
    await utilisateur.type(await screen.findByLabelText("Rechercher : Unités (au prélèvement)"), "dialyse");

    // Assert
    expect(await screen.findByText("1 sur 9 affichée")).toBeInTheDocument();
  });
});

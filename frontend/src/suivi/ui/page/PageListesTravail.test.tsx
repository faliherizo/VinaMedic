import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { AJOUTE, EN_ALERTE, ENCORE_LA, listesGarnies } from "../../../test/donneesListesTravail";
import { ListesTravailMemoire } from "../../../test/ListesTravailMemoire";
import { rendreRoute } from "../../../test/rendu";

function gestionnaire(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "suivi.listes-travail.gerer"];
  return configuration;
}

function rendre(listesTravail = listesGarnies(), langue = "fr-CA", adresse = "") {
  return { listesTravail, utilisateur: userEvent.setup(),
    ...rendreRoute(`/listes-travail${adresse}`, { listesTravail, langue, configuration: gestionnaire() }) };
}

/** Liste ouverte par une adresse partagée (VM-26) : liste, tri, filtres et page. */
async function ouvrirParLAdresse(adresse: string, listesTravail = listesGarnies()) {
  const rendu = rendre(listesTravail, "fr-CA", adresse);
  await screen.findByRole("table", { name: "Usagers de la liste" });
  return rendu;
}

function filtres(): HTMLElement {
  return screen.getByRole("form", { name: "Filtrer les usagers de la liste" });
}

async function ouvrirListe(nom = "Médecine 4e est", listesTravail = listesGarnies()) {
  const rendu = rendre(listesTravail);
  await rendu.utilisateur.click(await screen.findByRole("button", { name: `Ouvrir la liste ${nom}` }));
  await screen.findByRole("table", { name: "Usagers de la liste" });
  return rendu;
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrirCreation() {
  const rendu = rendre();
  await rendu.utilisateur.click(await screen.findByRole("button", { name: "Créer une liste de travail" }));
  await within(modale()).findByLabelText("Unité ou clinique ambulatoire");
  return rendu;
}

async function conflitDAnnotation() {
  const rendu = await ouvrirListe("Ma liste");
  await rendu.utilisateur.click(screen.getByRole("button", { name: "Annoter l'usager bbbbbbbb" }));
  rendu.listesTravail.usagers["l-perso"] = [{ ...AJOUTE, entree: { ...AJOUTE.entree, version: 7 } as typeof AJOUTE.entree }];
  await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'annotation" }));
  await within(modale()).findByRole("button", { name: "Recharger la version courante" });
  return rendu;
}

const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["listes", async () => { const rendu = rendre(); await screen.findByRole("button", { name: "Ouvrir la liste Ma liste" }); return rendu; }],
  ["aucune liste", async () => { const rendu = rendre(new ListesTravailMemoire()); await screen.findByText(/Aucune liste/); return rendu; }],
  ["liste ouverte", () => ouvrirListe()],
  ["liste sans usager", async () => {
    const rendu = rendre();
    await rendu.utilisateur.click(await screen.findByRole("button", { name: "Ouvrir la liste Infectiologie" }));
    await screen.findByText("Aucun usager ne figure dans cette liste.");
    return rendu;
  }],
  ["modale de création", ouvrirCreation],
  ["création refusée", async () => {
    const rendu = await ouvrirCreation();
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Créer la liste" }));
    await within(modale()).findByText("Ce champ est requis.");
    return rendu;
  }],
  ["modale d'annotation", async () => {
    const rendu = await ouvrirListe();
    await rendu.utilisateur.click(screen.getByRole("button", { name: "Annoter l'usager aaaaaaaa" }));
    return rendu;
  }],
  ["conflit d'annotation", conflitDAnnotation],
  ["filtres combinés portés par l'adresse", async () => {
    const rendu = await ouvrirParLAdresse("?liste=l-med&medecin=M-12&motif=PNEU&enAlerte=true");
    await within(filtres()).findByRole("checkbox", { name: "Dre Lemieux (M-12)" });
    return rendu;
  }],
  ["filtre refusé par le serveur", async () => {
    const memoire = listesGarnies();
    memoire.consulterUsagers = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "motif", code: "suivi.liste-travail.filtre.trop-de-valeurs" }]));
    const rendu = rendre(memoire, "fr-CA", "?liste=l-med&motif=PNEU");
    await screen.findByText(/au plus 50/);
    return rendu;
  }],
  ["modale de renommage", async () => {
    const rendu = await ouvrirListe();
    await rendu.utilisateur.click(screen.getByRole("button", { name: "Renommer la liste Médecine 4e est" }));
    return rendu;
  }],
];

describe("écran des listes de travail (VM-09, EF-09, EF-17)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("montre la localisation, le parcours, les alertes et le responsable du suivi de chaque usager", async () => {
    // Arrange
    await ouvrirListe();

    // Act
    const ligne = screen.getByRole("rowheader", { name: /aaaaaaaa/ }).closest("tr") as HTMLElement;

    // Assert
    expect(within(ligne).getByText(/Médecine 4e est \(Hôpital de Sept-Îles\)/)).toBeInTheDocument();
    expect(within(ligne).getByText(/10 jours/)).toBeInTheDocument();
    expect(within(ligne).getByText(/Médecine interne/)).toBeInTheDocument();
    expect(within(ligne).getByText(/Dre Lemieux/)).toBeInTheDocument();
    expect(within(ligne).getByText("Pneumonie")).toBeInTheDocument();
    expect(within(ligne).getByText(/78 ans/)).toBeInTheDocument();
    expect(within(ligne).getByText(/2 alertes ouvertes/)).toBeInTheDocument();
    expect(within(ligne).getByText("dont 1 nouvelle aujourd'hui")).toBeInTheDocument();
    expect(within(ligne).getByText(/Julie Roy, depuis le/)).toBeInTheDocument();
    expect(within(ligne).getByRole("link", { name: "Fiche de l'usager aaaaaaaa" })).toHaveAttribute("href",
      `/patients/${EN_ALERTE.patientId}`);
    expect(screen.getByRole("status")).toHaveTextContent("3 usagers dans cette liste.");
  });

  it("dit d'un usager sorti, ou dans une unité inconnue, ce qui est connu de son séjour", async () => {
    // Arrange
    await ouvrirListe();

    // Act
    const sorti = screen.getByRole("rowheader", { name: /cccccccc/ }).closest("tr") as HTMLElement;

    // Assert
    expect(within(sorti).getByText(/Sorti le/)).toBeInTheDocument();
    expect(within(sorti).getByText("1 alerte ouverte")).toBeInTheDocument();
    expect(within(screen.getByRole("rowheader", { name: /dddddddd/ }).closest("tr") as HTMLElement).getByText(/Unité non précisée/))
      .toBeInTheDocument();
  });

  it("trie par l'en-tête choisi, l'annonce, puis inverse l'ordre au second clic", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();
    await utilisateur.click(screen.getByRole("button", { name: /^Âge/ }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /^Âge/ }));

    // Assert
    await waitFor(() => { expect(listesTravail.appels).toContain("usagers l-med AGE desc false 1"); });
    expect(listesTravail.appels).toContain("usagers l-med AGE asc false 1");
    expect(screen.getByRole("columnheader", { name: /^Sexe, âge/ })).toHaveAttribute("aria-sort", "descending");
    expect(screen.getByRole("columnheader", { name: /^Alertes/ })).toHaveAttribute("aria-sort", "none");
  });

  it("regroupe le tableau en neuf colonnes, chaque colonne regroupée gardant un bouton de tri par donnée (maquette 08)", async () => {
    // Arrange
    await ouvrirListe();

    // Act
    const entetes = screen.getAllByRole("columnheader");

    // Assert
    expect(entetes).toHaveLength(9);
    expect(within(screen.getByRole("columnheader", { name: /^Sexe, âge/ })).getAllByRole("button")).toHaveLength(2);
    expect(within(screen.getByRole("columnheader", { name: /^Lieu et durée/ })).getByRole("button", { name: /^Durée/ }))
      .toBeInTheDocument();
    expect(within(screen.getByRole("columnheader", { name: /^Service et médecin/ })).getByRole("button", { name: /^Service/ }))
      .toBeInTheDocument();
  });

  it("porte le tri dans l'adresse, et l'omet quand il redevient celui par défaut", async () => {
    // Arrange
    const { utilisateur, routeur } = await ouvrirListe();
    await utilisateur.click(screen.getByRole("button", { name: /^Durée/ }));

    // Act
    const trie = routeur.state.location.search;

    // Assert
    expect(trie).toBe("?liste=l-med&tri=DUREE&ordre=asc");
    await utilisateur.click(screen.getByRole("button", { name: /^Alertes/ }));
    expect(routeur.state.location.search).toBe("?liste=l-med");
  });

  it("ne garde que les usagers en alerte quand le filtre est coché puis appliqué", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe("Ma liste");
    await utilisateur.click(within(filtres()).getByRole("checkbox", { name: "Usagers en alerte seulement" }));

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    expect(await screen.findByText("Aucun usager ne figure dans cette liste.")).toBeInTheDocument();
    expect(listesTravail.appels).toContain("usagers l-perso PRIORITE asc true 1");
  });

  it("combine médecin et motif proposés par la liste, « ou » dans un filtre, et les porte dans l'adresse (VM-26, EF-17)", async () => {
    // Arrange
    const { utilisateur, routeur } = await ouvrirListe();
    await utilisateur.click(await within(filtres()).findByRole("checkbox", { name: "Dre Lemieux (M-12)" }));
    await utilisateur.click(within(filtres()).getByRole("checkbox", { name: "Pneumonie" }));

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("rowheader", { name: /cccccccc/ })).not.toBeInTheDocument(); });
    expect(screen.getByRole("rowheader", { name: /aaaaaaaa/ })).toBeInTheDocument();
    expect(screen.getByRole("rowheader", { name: /dddddddd/ })).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?liste=l-med&medecin=M-12&motif=PNEU");
    expect(within(filtres()).getByRole("checkbox", { name: "Médecine interne" })).not.toBeChecked();
  });

  it("rend la même liste filtrée depuis une adresse partagée, une valeur que la liste ne porte plus restant décochable", async () => {
    // Act
    const { listesTravail } = await ouvrirParLAdresse("?liste=l-med&tri=AGE&ordre=desc&enAlerte=true&specialite=MED&specialite=CHI");

    // Assert
    expect(screen.getByRole("heading", { name: "Médecine 4e est" })).toBeInTheDocument();
    expect(listesTravail.appels).toContain("usagers l-med AGE desc true 1");
    expect(within(filtres()).getByRole("checkbox", { name: "Usagers en alerte seulement" })).toBeChecked();
    expect(await within(filtres()).findByRole("checkbox", { name: "Médecine interne" })).toBeChecked();
    expect(within(filtres()).getByRole("checkbox", { name: "CHI" })).toBeChecked();
  });

  it("efface les filtres d'un geste en gardant le tri", async () => {
    // Arrange
    const { utilisateur, routeur } = await ouvrirParLAdresse("?liste=l-med&tri=AGE&ordre=desc&enAlerte=true&motif=PNEU");

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Effacer les filtres" }));

    // Assert
    expect(routeur.state.location.search).toBe("?liste=l-med&tri=AGE&ordre=desc");
    expect(within(filtres()).getByRole("checkbox", { name: "Usagers en alerte seulement" })).not.toBeChecked();
  });

  it("porte la page dans l'adresse et revient à la première quand un filtre change", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.usagers["l-med"] = Array.from({ length: 12 }, (_, rang) => ({ ...ENCORE_LA, patientId: `${String(rang).padStart(8, "0")}-p` }));
    const { utilisateur, routeur } = await ouvrirParLAdresse("?liste=l-med", memoire);
    await utilisateur.click(within(screen.getByRole("region", { name: "Médecine 4e est" })).getByRole("button", { name: "Page suivante" }));
    await waitFor(() => { expect(routeur.state.location.search).toBe("?liste=l-med&page=2"); });

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    expect(routeur.state.location.search).toBe("?liste=l-med");
  });

  it("change de liste en repartant des critères par défaut", async () => {
    // Arrange
    const { utilisateur, routeur } = await ouvrirParLAdresse("?liste=l-med&motif=PNEU&page=2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Ouvrir la liste Ma liste" }));

    // Assert
    expect(routeur.state.location.search).toBe("?liste=l-perso");
  });

  it("relie au groupe du filtre le refus du serveur, et annonce l'échec de lecture des valeurs proposées", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.consulterUsagers = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "medecin", code: "suivi.liste-travail.filtre.code-trop-long" }]));
    memoire.lireValeursFiltres = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne"));

    // Act
    rendre(memoire, "fr-CA", "?liste=l-med&medecin=MD-1");

    // Assert
    const groupe = await screen.findByRole("group", { name: "Médecin traitant" });
    await waitFor(() => { expect(groupe).toHaveAccessibleDescription(/dépasse les 20 caractères/); });
    expect(await within(screen.getByRole("form", { name: "Filtrer les usagers de la liste" })).findByRole("alert")).toBeInTheDocument();
  });

  it("annote un membre de la portée en lui créant son entrée", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();
    await utilisateur.click(screen.getByRole("button", { name: "Annoter l'usager aaaaaaaa" }));
    await utilisateur.type(within(modale()).getByLabelText("Annotation"), "Hémocultures à revoir");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'annotation" }));

    // Assert
    expect(await screen.findByText("Hémocultures à revoir")).toBeInTheDocument();
    expect(listesTravail.appels).toContain(`inscrire l-med ${EN_ALERTE.patientId} false`);
  });

  it("retire un usager ajouté en modifiant son entrée sur la version lue", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe("Ma liste");
    await utilisateur.click(screen.getByRole("button", { name: "Retirer l'usager bbbbbbbb" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer de la liste" }));

    // Assert
    expect(await screen.findByText("Aucun usager ne figure dans cette liste.")).toBeInTheDocument();
    expect(listesTravail.appels).toContain(`modifier l-perso ${AJOUTE.patientId} 2`);
  });

  it("retire un membre de la portée sans entrée en l'inscrivant retiré", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();
    await utilisateur.click(screen.getByRole("button", { name: "Retirer l'usager aaaaaaaa" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer de la liste" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("rowheader", { name: /aaaaaaaa/ })).not.toBeInTheDocument(); });
    expect(listesTravail.appels).toContain(`inscrire l-med ${EN_ALERTE.patientId} true`);
  });

  it("nomme l'auteur d'une annotation concurrente puis recharge la liste sans fermer la modale", async () => {
    // Arrange
    const rendu = await conflitDAnnotation();

    // Act
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText(/Version courante rechargée/)).toBeInTheDocument();
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'annotation" }));
    await waitFor(() => { expect(rendu.listesTravail.appels).toContain(`modifier l-perso ${AJOUTE.patientId} 7`); });
  });

  it("annonce le refus du serveur sans nommer de conflit", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe("Ma liste");
    listesTravail.modifierUsager = () => Promise.reject(new ErreurApi(422, "suivi.liste-travail.pleine"));
    await utilisateur.click(screen.getByRole("button", { name: "Annoter l'usager bbbbbbbb" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'annotation" }));

    // Assert
    expect(await within(modale()).findByText("Cette liste compte déjà 500 usagers ajoutés ou retirés.")).toBeInTheDocument();
  });

  it("exporte la liste vers Excel avec le tri et le filtre de l'écran", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter vers Excel" }));

    // Assert
    await waitFor(() => { expect(listesTravail.exports).toEqual([{ tri: "PRIORITE", ordre: "asc", enAlerte: false, medecins: [],
      motifs: [], specialites: [] }]); });
  });

  it("annonce l'échec d'un export", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();
    listesTravail.exporter = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter vers Excel" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});

describe("création et renommage d'une liste (VM-09, CA-1)", () => {
  it("crée une liste d'unité et l'ouvre", async () => {
    // Arrange
    const { utilisateur } = await ouvrirCreation();
    await utilisateur.type(within(modale()).getByLabelText("Nom de la liste"), "Chirurgie");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Unité ou clinique ambulatoire"), "u-1");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Créer la liste" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Chirurgie" })).toBeInTheDocument();
    expect(screen.getByText("Portée : unité ou clinique Médecine 4e est.")).toBeInTheDocument();
  });

  it("propose les spécialités en cours pour une liste de spécialité", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirCreation();
    await utilisateur.type(within(modale()).getByLabelText("Nom de la liste"), "Médecine interne");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Portée"), "SPECIALITE");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Spécialité médicale"), "MED");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Créer la liste" }));

    // Assert
    expect(await screen.findByText("Portée : spécialité MED.")).toBeInTheDocument();
    expect(listesTravail.listes.at(-1)).toMatchObject({ nature: "SPECIALITE", specialiteCode: "MED" });
  });

  it("demande le code reçu de l'ADT quand aucune spécialité n'est en cours, et rien pour une liste personnelle", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.options = { ...memoire.options, specialites: [] };
    const { utilisateur } = rendre(memoire);
    await utilisateur.click(await screen.findByRole("button", { name: "Créer une liste de travail" }));
    await within(modale()).findByLabelText("Unité ou clinique ambulatoire");

    // Act
    await utilisateur.selectOptions(within(modale()).getByLabelText("Portée"), "SPECIALITE");

    // Assert
    expect(within(modale()).getByLabelText("Code de la spécialité (ADT)")).toBeInTheDocument();
    await utilisateur.selectOptions(within(modale()).getByLabelText("Portée"), "PERSONNELLE");
    expect(within(modale()).getByText("Vous ajouterez les usagers un à un depuis leur fiche.")).toBeInTheDocument();
  });

  it("annonce un nom déjà pris", async () => {
    // Arrange
    const { utilisateur } = await ouvrirCreation();
    await utilisateur.type(within(modale()).getByLabelText("Nom de la liste"), "Ma liste");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Créer la liste" }));

    // Assert
    expect(await within(modale()).findByText("Une liste porte déjà ce nom : choisissez-en un autre.")).toBeInTheDocument();
  });

  it("renomme après avoir rechargé la version d'une modification concurrente", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();
    await utilisateur.click(screen.getByRole("button", { name: "Renommer la liste Médecine 4e est" }));
    listesTravail.listes[0] = { ...listesTravail.listes[0], version: 4 } as (typeof listesTravail.listes)[number];
    await utilisateur.click(within(modale()).getByRole("button", { name: "Renommer" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    await within(modale()).findByText(/Version courante rechargée/);
    await utilisateur.clear(within(modale()).getByLabelText("Nom de la liste"));
    await utilisateur.type(within(modale()).getByLabelText("Nom de la liste"), "Médecine 4e");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Renommer" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Médecine 4e" })).toBeInTheDocument();
  });

  it("annonce une liste devenue introuvable", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.lireListe = () => Promise.reject(new ErreurApi(404, "suivi.liste-travail-introuvable"));
    const { utilisateur } = rendre(memoire);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Ouvrir la liste Ma liste" }));

    // Assert
    expect(await screen.findByText("Cette liste de travail est introuvable.")).toBeInTheDocument();
  });

  it("est traduit en anglais", async () => {
    // Arrange
    rendre(listesGarnies(), "en-CA");

    // Act
    const bouton = await screen.findByRole("button", { name: "Open the Médecine 4e est list" });

    // Assert
    expect(bouton).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "Work lists" })).toBeInTheDocument();
  });

  it("ferme la modale de création sans rien créer", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirCreation();

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(listesTravail.listes).toHaveLength(3);
  });

  it("annonce l'échec de lecture des unités et spécialités proposées", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.lireOptions = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
    const { utilisateur } = rendre(memoire);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Créer une liste de travail" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
    expect(within(within(modale()).getByLabelText("Unité ou clinique ambulatoire")).getAllByRole("option")).toHaveLength(1);
  });

  it("annonce l'échec de la relecture d'une liste modifiée entre-temps", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();
    await utilisateur.click(screen.getByRole("button", { name: "Renommer la liste Médecine 4e est" }));
    listesTravail.listes[0] = { ...listesTravail.listes[0], version: 4 } as (typeof listesTravail.listes)[number];
    await utilisateur.click(within(modale()).getByRole("button", { name: "Renommer" }));
    listesTravail.lireListe = () => Promise.reject(new ErreurApi(404, "suivi.liste-travail-introuvable"));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Cette liste de travail est introuvable.")).toBeInTheDocument();
  });

  it("relie au champ l'annotation refusée par le serveur", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe("Ma liste");
    listesTravail.modifierUsager = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "annotation", code: "suivi.liste-travail.annotation-trop-longue" }]));
    await utilisateur.click(screen.getByRole("button", { name: "Annoter l'usager bbbbbbbb" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'annotation" }));

    // Assert
    expect(await within(modale()).findAllByText("L'annotation dépasse 1 000 caractères : raccourcissez-la.")).not.toHaveLength(0);
    expect(within(modale()).getByLabelText("Annotation")).toHaveAttribute("aria-invalid", "true");
  });

  it("annonce un renommage refusé pour un nom déjà pris", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrirListe();
    listesTravail.renommerListe = () => Promise.reject(new ErreurApi(409, "suivi.liste-travail.nom-deja-utilise"));
    await utilisateur.click(screen.getByRole("button", { name: "Renommer la liste Médecine 4e est" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Renommer" }));

    // Assert
    expect(await within(modale()).findByText("Une liste porte déjà ce nom : choisissez-en un autre.")).toBeInTheDocument();
  });

  it("annonce l'échec de lecture des listes", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.listerListes = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne"));

    // Act
    rendre(memoire);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("annonce l'échec de lecture des usagers d'une liste", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.consulterUsagers = () => Promise.reject(new ErreurApi(422, "suivi.liste-travail.trop-volumineuse"));
    const { utilisateur } = rendre(memoire);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Ouvrir la liste Médecine 4e est" }));

    // Assert
    expect(await screen.findByText("Cette liste compte plus de 500 usagers : restreignez sa portée.")).toBeInTheDocument();
  });
});

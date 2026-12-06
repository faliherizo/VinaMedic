import { describe, expect, it } from "vitest";
import type { FiltresConsommation } from "../modele/Consommation";
import { axesRetenus, classesAtcSaisies, erreursDesFiltres, filtresDepuisUrl, medecinsSaisis, parametresDesFiltres } from "./filtres";

const PAR_DEFAUT = { du: "2026-10-01", au: "2026-10-31" };

const FILTRES: FiltresConsommation = { du: "2026-07-01", au: "2026-07-10", installations: [], unites: [], molecules: [], classesAtc: [],
  voies: [], medecins: [], regrouperPar: [], page: 1 };

describe("filtres de la consommation", () => {
  it("propose la période par défaut quand l'URL n'en porte pas, première page, aucun filtre", () => {
    // Act
    const filtres = filtresDepuisUrl(new URLSearchParams(""), PAR_DEFAUT);

    // Assert
    expect(filtres).toEqual({ ...FILTRES, ...PAR_DEFAUT });
  });

  it("lit les filtres répétés de l'URL, sans doublon ni valeur vide, préfixes ATC en majuscules, axes dans l'ordre des colonnes", () => {
    // Arrange
    const url = new URLSearchParams("du=2026-07-01&au=2026-07-10&unite=a&unite=b&unite=a&unite=&molecule=AMOX&classeAtc=j01d"
      + "&classeAtc=J01D&voie=IV&medecin=1234567&medecin=1234567&installation=h1&regrouperPar=VOIE&regrouperPar=UNITE&regrouperPar=INCONNU&page=3");

    // Act
    const filtres = filtresDepuisUrl(url, PAR_DEFAUT);

    // Assert
    expect(filtres).toEqual({ du: "2026-07-01", au: "2026-07-10", installations: ["h1"], unites: ["a", "b"], molecules: ["AMOX"],
      classesAtc: ["J01D"], voies: ["IV"], medecins: ["1234567"], regrouperPar: ["UNITE", "VOIE"], page: 3 });
  });

  it.each([["0"], ["-2"], ["1.5"], ["deux"]])("ramène une page « %s » à la première", (page) => {
    // Act
    const filtres = filtresDepuisUrl(new URLSearchParams({ page }), PAR_DEFAUT);

    // Assert
    expect(filtres.page).toBe(1);
  });

  it("sérialise les filtres en paramètres répétés, communs à l'écran et à l'API", () => {
    // Arrange
    const filtres = { ...FILTRES, unites: ["a", "b"], classesAtc: ["J01D"], regrouperPar: ["UNITE", "MOLECULE"] as const, page: 2 };

    // Act
    const parametres = new URLSearchParams(parametresDesFiltres(filtres)).toString();

    // Assert
    expect(parametres).toBe("du=2026-07-01&au=2026-07-10&unite=a&unite=b&classeAtc=J01D&regrouperPar=UNITE&regrouperPar=MOLECULE&page=2");
  });

  it("relit à l'identique les filtres qu'elle a sérialisés", () => {
    // Arrange
    const filtres = { ...FILTRES, installations: ["h1"], molecules: ["AMOX", "VANCO"], voies: ["PO"], regrouperPar: ["INSTALLATION"] as const };

    // Act
    const relus = filtresDepuisUrl(new URLSearchParams(parametresDesFiltres(filtres)), PAR_DEFAUT);

    // Assert
    expect(relus).toEqual(filtres);
  });

  it("découpe une saisie libre de préfixes ATC", () => {
    // Act
    const classes = classesAtcSaisies(" j01d, J01XA;J01D  ");

    // Assert
    expect(classes).toEqual(["J01D", "J01XA"]);
  });

  it("découpe une saisie libre d'identifiants de médecin, casse conservée, sans doublon (VM-18)", () => {
    // Act
    const medecins = medecinsSaisis(" 1234567, ab-12;1234567  Dr.X ");

    // Assert
    expect(medecins).toEqual(["1234567", "ab-12", "Dr.X"]);
  });

  it("sérialise le filtre et l'axe du médecin prescripteur, en dernier, comme l'API les attend (VM-18)", () => {
    // Act
    const parametres = parametresDesFiltres({ ...FILTRES, voies: ["IV"], medecins: ["1234567", "7654321"], regrouperPar: ["MEDECIN"] });

    // Assert
    expect(parametres).toEqual([["du", "2026-07-01"], ["au", "2026-07-10"], ["voie", "IV"], ["medecin", "1234567"], ["medecin", "7654321"],
      ["regrouperPar", "MEDECIN"], ["page", "1"]]);
  });

  it("ne retient que les axes connus, sans doublon", () => {
    // Act
    const axes = axesRetenus(["CLASSE_ATC", "INSTALLATION", "CLASSE_ATC", "PRESCRIPTEUR"]);

    // Assert
    expect(axes).toEqual(["INSTALLATION", "CLASSE_ATC"]);
  });

  it("accepte une période valide d'au plus 366 jours et des préfixes ATC de chaque niveau", () => {
    // Arrange
    const filtres = { ...FILTRES, du: "2028-01-01", au: "2028-12-31", classesAtc: ["J", "J01", "J01D", "J01DD", "J01DD04"] };

    // Act
    const erreurs = erreursDesFiltres(filtres);

    // Assert
    expect(erreurs).toEqual([]);
  });

  it.each([
    ["dates absentes", { du: "", au: " " }, [{ champ: "du", code: "dateRequise" }, { champ: "au", code: "dateRequise" }]],
    ["dates impossibles", { du: "2026-02-30", au: "demain" }, [{ champ: "du", code: "dateInvalide" }, { champ: "au", code: "dateInvalide" }]],
    ["période inversée", { du: "2026-07-10", au: "2026-07-01" }, [{ champ: "au", code: "periodeInversee" }]],
    ["période de plus de 366 jours", { du: "2026-01-01", au: "2027-01-02" }, [{ champ: "au", code: "periodeTropLongue" }]],
    ["préfixe ATC mal formé", { classesAtc: ["J01", "J1D"] }, [{ champ: "classeAtc", code: "classeAtcInvalide" }]],
    ["identifiant de médecin mal formé", { medecins: ["1234567", "-12"] }, [{ champ: "medecin", code: "medecinInvalide" }]],
    ["identifiant de médecin trop long", { medecins: ["1".repeat(61)] }, [{ champ: "medecin", code: "medecinInvalide" }]],
    ["trop de valeurs", { unites: Array.from({ length: 51 }, (_inutile, rang) => `u-${String(rang)}`) },
      [{ champ: "unite", code: "tropDeValeurs" }]],
  ])("refuse en nommant le filtre : %s", (_cas, ecart, attendues) => {
    // Act
    const erreurs = erreursDesFiltres({ ...FILTRES, ...ecart });

    // Assert
    expect(erreurs).toEqual(attendues);
  });
});

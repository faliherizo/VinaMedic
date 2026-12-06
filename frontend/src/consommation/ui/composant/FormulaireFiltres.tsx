import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { GroupeCases } from "../../../commun/ui/composant/GroupeCases";
import { useDimensionsConsommation } from "../../application/cas-utilisation/useConsommation";
import type { DimensionsConsommation, FiltresConsommation } from "../../domaine/modele/Consommation";
import { AXES, axesRetenus, classesAtcSaisies, medecinsSaisis } from "../../domaine/regle/filtres";
import { libelleLieu, libelleMolecule } from "../../domaine/regle/formatage";
import { ChampSaisie } from "./ChampSaisie";

type Messages = Readonly<Record<string, string>>;

interface Proprietes {
  readonly filtres: FiltresConsommation;
  /** Message traduit par nom de filtre (paramètre de l'API). */
  readonly messages: Messages;
  readonly onAppliquer: (filtres: FiltresConsommation) => void;
}

/** Filtres de la population, repliables ; ouverts d'office dès qu'un filtre est actif ou refusé. */
const FILTRES_POPULATION = ["installation", "unite", "molecule", "classeAtc", "voie", "medecin"] as const;

/** Les cases cochées d'un filtre : `getAll` rend des textes (le formulaire ne porte aucun fichier). */
function filtresSoumis(donnees: FormData): FiltresConsommation {
  const valeurs = (nom: string) => donnees.getAll(nom).map(String);
  return {
    du: valeurDuChamp(donnees, "du"), au: valeurDuChamp(donnees, "au"), installations: valeurs("installation"), unites: valeurs("unite"),
    molecules: valeurs("molecule"), classesAtc: classesAtcSaisies(valeurDuChamp(donnees, "classeAtc")), voies: valeurs("voie"),
    medecins: medecinsSaisis(valeurDuChamp(donnees, "medecin")), regrouperPar: axesRetenus(valeurs("regrouperPar")), page: 1,
  };
}

function CasesDimensions({ dimensions, filtres, messages }: { readonly dimensions: DimensionsConsommation;
  readonly filtres: FiltresConsommation; readonly messages: Messages; }) {
  const { t, i18n } = useTranslation();
  const unites = dimensions.installations.flatMap((installation) => installation.unites.map((unite) => ({ valeur: unite.id,
    libelle: t("consommation.filtres.uniteDe", { installation: installation.code, unite: libelleLieu(unite) ?? t("consommation.lieuRetire") }) })));
  return (
    <>
      <GroupeCases legende={t("consommation.filtres.installations")} nom="installation" choisies={filtres.installations}
        options={dimensions.installations.map((installation) => ({ valeur: installation.id,
          libelle: t("consommation.filtres.installationDe", { code: installation.code, nom: installation.nom }) }))}
        message={messages["installation"]} />
      <GroupeCases legende={t("consommation.filtres.unites")} nom="unite" choisies={filtres.unites} options={unites} message={messages["unite"]} />
      <GroupeCases legende={t("consommation.filtres.molecules")} nom="molecule" choisies={filtres.molecules} message={messages["molecule"]}
        options={dimensions.molecules.map((molecule) => ({ valeur: molecule.code, libelle: libelleMolecule(molecule, i18n.language) }))} />
      <GroupeCases legende={t("consommation.filtres.voies")} nom="voie" choisies={filtres.voies} message={messages["voie"]}
        options={dimensions.voies.map((voie) => ({ valeur: voie, libelle: voie }))} />
    </>
  );
}

function FiltresPopulation({ filtres, messages }: { readonly filtres: FiltresConsommation; readonly messages: Messages }) {
  const { t } = useTranslation();
  const dimensions = useDimensionsConsommation();
  const actifs = [filtres.installations, filtres.unites, filtres.molecules, filtres.classesAtc, filtres.voies, filtres.medecins]
    .filter((valeurs) => valeurs.length > 0).length;
  const estOuvert = actifs > 0 || FILTRES_POPULATION.some((nom) => messages[nom] !== undefined);
  return (
    <details className="filtres-affines" open={estOuvert}>
      <summary>{t("consommation.filtres.affiner", { count: actifs })}</summary>
      {dimensions.isPending && <p role="status">{t("commun.chargement")}</p>}
      {dimensions.isError && <AlerteErreur erreur={dimensions.error} />}
      {dimensions.data !== undefined && <CasesDimensions dimensions={dimensions.data} filtres={filtres} messages={messages} />}
      <ChampSaisie libelle={t("consommation.filtres.classeAtc")} nom="classeAtc" defaultValue={filtres.classesAtc.join(" ")}
        aide={t("consommation.filtres.aideClasseAtc")} message={messages["classeAtc"]} />
      <ChampSaisie libelle={t("consommation.filtres.medecin")} nom="medecin" defaultValue={filtres.medecins.join(" ")}
        aide={t("consommation.filtres.aideMedecin")} message={messages["medecin"]} />
    </details>
  );
}

/** Filtres combinés (EF-04) : la soumission les porte dans l'URL, première page des lignes. */
export function FormulaireFiltres({ filtres, messages, onAppliquer }: Proprietes) {
  const { t } = useTranslation();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onAppliquer(filtresSoumis(new FormData(evenement.currentTarget)));
  };
  return (
    <form role="search" aria-label={t("consommation.filtres.libelle")} onSubmit={soumettre} noValidate className="filtres-consommation">
      <div className="periode-consommation">
        <ChampSaisie libelle={t("consommation.filtres.du")} nom="du" type="date" defaultValue={filtres.du} required message={messages["du"]} />
        <ChampSaisie libelle={t("consommation.filtres.au")} nom="au" type="date" defaultValue={filtres.au} required message={messages["au"]} />
      </div>
      <FiltresPopulation filtres={filtres} messages={messages} />
      <GroupeCases legende={t("consommation.filtres.regrouperPar")} nom="regrouperPar" choisies={filtres.regrouperPar}
        options={AXES.map((axe) => ({ valeur: axe, libelle: t(`consommation.axe.${axe}`) }))} message={messages["regrouperPar"]} />
      <div className="actions">
        <button type="submit">{t("consommation.filtres.afficher")}</button>
      </div>
    </form>
  );
}

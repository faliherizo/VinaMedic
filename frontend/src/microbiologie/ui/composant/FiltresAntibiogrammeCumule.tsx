import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire } from "../../../commun/ui/composant/ChampFormulaire";
import { useOptionsCumul } from "../../application/cas-utilisation/useAntibiogrammeCumule";
import type { FiltreMultiple, FiltresCumul, OptionsCumul } from "../../domaine/modele/AntibiogrammeCumule";
import { FILTRES_MULTIPLES, filtresDesParametres } from "../../domaine/regle/filtresCumul";
import { SEUIL_RECHERCHE, correspondALaRecherche } from "../../../commun/domaine/regle/rechercheOptions";

interface Option {
  readonly valeur: string;
  readonly libelle: string;
}

/** Valeurs proposées à chaque filtre, libellées dans la langue de l'interface ; une unité est précédée de son installation. */
function optionsDu(nom: FiltreMultiple, options: OptionsCumul, langue: string): readonly Option[] {
  const installation = (id: string) => options.installations.find((candidate) => candidate.id === id)?.nom ?? "";
  switch (nom) {
    case "installation":
      return options.installations.map(({ id, nom: libelle }) => ({ valeur: id, libelle }));
    case "unite":
      return options.unites.map(({ id, installationId, nom: unite }) => ({ valeur: id,
        libelle: [installation(installationId), unite].filter((morceau) => morceau !== "").join(" — ") }));
    case "typeSpecimen":
    case "organisme":
      return options[nom === "organisme" ? "organismes" : "typesSpecimen"].map(({ id, code, libelles }) => ({ valeur: id,
        libelle: libelleTraduit(libelles, langue, code) }));
    case "antimicrobien":
      return options.antimicrobiens.map(({ code, libelles }) => ({ valeur: code, libelle: `${libelleTraduit(libelles, langue, code)} (${code})` }));
    case "classeAtc":
      return options.classesAtc.map((classe) => ({ valeur: classe, libelle: classe }));
  }
}

interface ProprietesCases {
  readonly nom: FiltreMultiple;
  readonly options: readonly Option[];
  readonly choisies: readonly string[];
  readonly erreur: unknown;
}

/**
 * Recherche dans une longue liste de cases (VM-14b) : les cases qui ne correspondent pas sont masquées, jamais décochées — une case
 * cochée et masquée reste soumise. Le nombre de valeurs affichées est annoncé sans déplacer le focus.
 */
function RechercheCases({ nom, saisie, affichees, total, onSaisir }: { readonly nom: FiltreMultiple; readonly saisie: string;
  readonly affichees: number; readonly total: number; readonly onSaisir: (saisie: string) => void; }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ recherche-cases">
      <label htmlFor={id}>{t("microbiologie.cumul.filtres.rechercher", { filtre: t(`microbiologie.cumul.filtres.${nom}`) })}</label>
      <input id={id} type="search" value={saisie} onChange={(evenement) => { onSaisir(evenement.target.value); }}
        aria-describedby={`${id}-nombre`} />
      <p id={`${id}-nombre`} role="status">{t("microbiologie.cumul.filtres.affichees", { count: affichees, total })}</p>
    </div>
  );
}

/** Choix multiples d'un filtre : cases à cocher natives de 44 px ; l'erreur de l'API pour ce paramètre est reliée au groupe. */
function CasesFiltre({ nom, options, choisies, erreur }: ProprietesCases) {
  const { t } = useTranslation();
  const id = useId();
  const [saisie, setSaisie] = useState("");
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const visibles = new Set(options.filter((option) => correspondALaRecherche(option.libelle, saisie)).map((option) => option.valeur));
  return (
    <fieldset className="champ-formulaire" aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
      <legend>{t(`microbiologie.cumul.filtres.${nom}`)}</legend>
      {code !== undefined && (
        <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`, { defaultValue: t("commun.erreur.commun.validation.invalide") })}</p>
      )}
      {options.length >= SEUIL_RECHERCHE && (
        <RechercheCases nom={nom} saisie={saisie} affichees={visibles.size} total={options.length} onSaisir={setSaisie} />
      )}
      {options.length === 0 ? <p>{t("microbiologie.cumul.filtres.aucuneOption")}</p> : (
        <div className="cases-filtre">
          {options.map((option) => (
            <label key={option.valeur} className="case" hidden={!visibles.has(option.valeur)}>
              <input type="checkbox" name={nom} value={option.valeur} defaultChecked={choisies.includes(option.valeur)} />
              {option.libelle}
            </label>
          ))}
        </div>
      )}
    </fieldset>
  );
}

interface Proprietes {
  readonly filtres: FiltresCumul;
  /** Refus du dernier calcul : les erreurs nommant `du` ou `au` s'affichent sous le champ. */
  readonly erreur: unknown;
  readonly onCalculer: (filtres: FiltresCumul) => void;
}

/** Valeurs proposées aux filtres multiples, ou l'état de leur lecture. */
function PrecisionsPerimetre({ filtres, erreur }: Omit<Proprietes, "onCalculer">) {
  const { t, i18n } = useTranslation();
  const options = useOptionsCumul();
  const nombre = FILTRES_MULTIPLES.filter((nom) => filtres[nom].length > 0).length;
  return (
    <details className="precisions-perimetre" open={nombre > 0}>
      <summary>{t("microbiologie.cumul.filtres.precisions", { count: nombre })}</summary>
      <p>{t("microbiologie.cumul.filtres.indication")}</p>
      {options.isPending && <p role="status">{t("commun.chargement")}</p>}
      {options.isError && <AlerteErreur erreur={options.error} />}
      {options.isSuccess && FILTRES_MULTIPLES.map((nom) => (
        <CasesFiltre key={nom} nom={nom} options={optionsDu(nom, options.data, i18n.language)} choisies={filtres[nom]} erreur={erreur} />
      ))}
    </details>
  );
}

/**
 * Périmètre du calcul (EF-04) : période obligatoire, puis filtres à valeurs multiples. Soumettre remplace les paramètres de l'URL :
 * recharger la page ou partager l'adresse rejoue le même calcul.
 */
export function FiltresAntibiogrammeCumule({ filtres, erreur, onCalculer }: Proprietes) {
  const { t } = useTranslation();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onCalculer(filtresDesParametres((nom) => donnees.getAll(nom).filter((valeur): valeur is string => typeof valeur === "string")));
  };
  return (
    <form onSubmit={soumettre} noValidate aria-label={t("microbiologie.cumul.filtres.titre")} className="filtres-cumul">
      <div className="periode-cumul">
        <ChampFormulaire libelle={t("microbiologie.cumul.filtres.du")} nom="du" type="date" erreur={erreur} valeurInitiale={filtres.du} />
        <ChampFormulaire libelle={t("microbiologie.cumul.filtres.au")} nom="au" type="date" erreur={erreur} valeurInitiale={filtres.au}
          aide={t("microbiologie.cumul.filtres.aidePeriode")} />
      </div>
      <PrecisionsPerimetre filtres={filtres} erreur={erreur} />
      <div className="actions"><button type="submit">{t("microbiologie.cumul.filtres.calculer")}</button></div>
    </form>
  );
}

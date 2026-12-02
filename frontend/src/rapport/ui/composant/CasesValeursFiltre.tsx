import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { SEUIL_RECHERCHE, correspondALaRecherche } from "../../../commun/domaine/regle/rechercheOptions";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useValeursFiltre } from "../../application/cas-utilisation/useRapports";
import type { ValeurFiltre } from "../../domaine/modele/Rapport";

interface Option {
  readonly valeur: string;
  readonly libelle: string;
}

/**
 * Options d'un filtre libellées dans la langue de l'interface. Une valeur déjà choisie que le référentiel ne propose plus (retirée,
 * ou saisie dans l'adresse) reste affichée et cochée sous sa valeur brute : la décocher est un choix, jamais une perte silencieuse.
 */
function optionsDu(valeurs: readonly ValeurFiltre[], choisies: readonly string[], langue: string): readonly Option[] {
  const connues = new Set(valeurs.map((valeur) => valeur.valeur));
  return [...valeurs.map(({ valeur, libelles }) => ({ valeur, libelle: libelleTraduit(libelles, langue, valeur) })),
    ...choisies.filter((valeur) => !connues.has(valeur)).map((valeur) => ({ valeur, libelle: valeur }))];
}

function Recherche({ libelle, saisie, affichees, total, onSaisir }: { readonly libelle: string; readonly saisie: string;
  readonly affichees: number; readonly total: number; readonly onSaisir: (saisie: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ recherche-cases">
      <label htmlFor={id}>{t("rapport.formulaire.rechercher", { filtre: libelle })}</label>
      <input id={id} type="search" value={saisie} onChange={(evenement) => { onSaisir(evenement.target.value); }}
        aria-describedby={`${id}-nombre`} />
      <p id={`${id}-nombre`} role="status">{t("rapport.formulaire.affichees", { count: affichees, total })}</p>
    </div>
  );
}

/** Cases d'un filtre ; la recherche masque les cases sans les décocher : une case cochée et masquée reste soumise. */
function Cases({ nom, libelle, options, choisies }: { readonly nom: string; readonly libelle: string; readonly options: readonly Option[];
  readonly choisies: readonly string[] }) {
  const { t } = useTranslation();
  const [saisie, setSaisie] = useState("");
  const visibles = new Set(options.filter((option) => correspondALaRecherche(option.libelle, saisie)).map((option) => option.valeur));
  if (options.length === 0) return <p>{t("rapport.formulaire.aucuneValeur")}</p>;
  return (
    <>
      {options.length >= SEUIL_RECHERCHE && (
        <Recherche libelle={libelle} saisie={saisie} affichees={visibles.size} total={options.length} onSaisir={setSaisie} />
      )}
      <div className="cases-filtre">
        {options.map((option) => (
          <label key={option.valeur} className="case" hidden={!visibles.has(option.valeur)}>
            <input type="checkbox" name={`filtre-${nom}`} value={option.valeur} defaultChecked={choisies.includes(option.valeur)} />
            {option.libelle}
          </label>
        ))}
      </div>
    </>
  );
}

interface Proprietes {
  readonly nom: string;
  readonly choisies: readonly string[];
  /** Refus de ce filtre (déjà traduit), relié au groupe de cases (3.3.1). */
  readonly message: string | undefined;
}

/**
 * Filtre d'un rapport (EF-04, VM-15b) : les valeurs du référentiel du tenant en cases à cocher natives de 44 px, plutôt qu'une saisie
 * de codes ; les valeurs cochées sont soumises sous `filtre-<nom>`. Aucune case cochée : aucun filtre.
 */
export function CasesValeursFiltre({ nom, choisies, message }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const valeurs = useValeursFiltre(nom);
  const libelle = t(`rapport.filtre.${nom}`);
  return (
    <fieldset className="champ-formulaire" aria-describedby={message === undefined ? undefined : `${id}-erreur`}>
      <legend>{libelle}</legend>
      {message !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{message}</p>}
      {valeurs.isPending && <p role="status">{t("commun.chargement")}</p>}
      {valeurs.isError && <AlerteErreur erreur={valeurs.error} />}
      {valeurs.isSuccess && <Cases nom={nom} libelle={libelle} options={optionsDu(valeurs.data, choisies, i18n.language)} choisies={choisies} />}
    </fieldset>
  );
}

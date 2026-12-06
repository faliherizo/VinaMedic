import { useId } from "react";
import { useTranslation } from "react-i18next";

export interface OptionCase {
  readonly valeur: string;
  readonly libelle: string;
}

interface Proprietes {
  readonly legende: string;
  readonly nom: string;
  readonly options: readonly OptionCase[];
  readonly choisies: readonly string[];
  readonly message?: string | undefined;
}

/** Valeurs cochées d'un groupe de cases, dans l'ordre du formulaire. */
export function valeursCochees(formulaire: FormData, nom: string): readonly string[] {
  return formulaire.getAll(nom).filter((valeur): valeur is string => typeof valeur === "string");
}

/** Filtre à valeurs multiples : cases natives de 44 px dans un groupe légendé ; le message du filtre est relié au groupe. */
export function GroupeCases({ legende, nom, options, choisies, message }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <fieldset className="champ-formulaire" aria-describedby={message === undefined ? undefined : `${id}-erreur`}>
      <legend>{legende}</legend>
      {options.length === 0 ? <p>{t("commun.filtres.aucuneValeur")}</p> : (
        <div className="cases">
          {options.map((option) => (
            <label key={option.valeur} className="case">
              <input type="checkbox" name={nom} value={option.valeur} defaultChecked={choisies.includes(option.valeur)} />
              {option.libelle}
            </label>
          ))}
        </div>
      )}
      {message !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{message}</p>}
    </fieldset>
  );
}

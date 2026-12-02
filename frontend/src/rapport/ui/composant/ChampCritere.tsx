import { useId, type ReactNode } from "react";

interface Proprietes {
  readonly libelle: string;
  /** Message de refus (déjà traduit) : affiché sous le champ et relié à lui (3.3.1). */
  readonly message: string | undefined;
  readonly children: (attributs: { readonly id: string; readonly "aria-invalid": boolean; readonly "aria-describedby"?: string }) => ReactNode;
}

/** Champ libellé d'un critère de rapport : le refus éventuel est relié au contrôle par `aria-describedby`. */
export function ChampCritere({ libelle, message, children }: Proprietes) {
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {children({ id, "aria-invalid": message !== undefined, ...(message === undefined ? {} : { "aria-describedby": `${id}-erreur` }) })}
      {message !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{message}</p>}
    </div>
  );
}

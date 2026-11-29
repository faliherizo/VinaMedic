import { Pagination } from "../../../commun/ui/composant/Pagination";

export interface Choix {
  readonly valeur: string;
  readonly libelle: string;
}

interface Proprietes {
  readonly legende: string;
  readonly nom: string;
  readonly choix: readonly Choix[];
  readonly page: number;
  readonly totalPages: number;
  readonly onPage: (page: number) => void;
}

/** Choix unique parmi une liste paginée côté serveur : boutons radio natifs groupés sous leur légende (WCAG 1.3.1), cibles de 44 px. */
export function ChoixPagine({ legende, nom, choix, page, totalPages, onPage }: Proprietes) {
  return (
    <fieldset>
      <legend>{legende}</legend>
      {choix.map((option) => (
        <label key={option.valeur} className="case">
          <input type="radio" name={nom} value={option.valeur} required />
          {option.libelle}
        </label>
      ))}
      <Pagination page={page} totalPages={totalPages} onChanger={onPage} />
    </fieldset>
  );
}

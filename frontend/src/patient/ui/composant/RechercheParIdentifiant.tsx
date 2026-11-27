import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useRechercheParIdentifiant } from "../../application/cas-utilisation/useRechercheParIdentifiant";
import { useTypesRecherchables } from "../../application/cas-utilisation/useTypesRecherchables";
import type { IdentifiantRecherche, PagePatients, TypeRecherchable } from "../../domaine/modele/Patient";
import { estIdentifiantRecherchable } from "../../domaine/regle/estIdentifiantRecherchable";
import { TableauPatients } from "./TableauPatients";

function texte(valeur: FormDataEntryValue | null): string {
  return typeof valeur === "string" ? valeur : "";
}

function libelle(type: TypeRecherchable, langue: string): string {
  return type.libelles[langue] ?? type.libelles["fr-CA"] ?? type.code;
}

interface ProprietesResultats {
  readonly page: PagePatients;
  readonly onChanger: (page: number) => void;
}

function ResultatsIdentifiant({ page, onChanger }: ProprietesResultats) {
  const { t } = useTranslation();
  if (page.elements.length === 0) return <p>{t("patient.recherche.aucun")}</p>;
  return (
    <>
      <TableauPatients patients={page.elements} legende={t("patient.recherche.identifiant.resultats")} />
      <Pagination page={page.page} totalPages={page.totalPages} onChanger={onChanger} />
    </>
  );
}

interface ProprietesFormulaire {
  readonly titre: string;
  readonly types: readonly TypeRecherchable[];
  readonly estIncomplete: boolean;
  readonly onSoumettre: (identifiant: IdentifiantRecherche) => void;
}

function FormulaireIdentifiant({ titre, types, estIncomplete, onSoumettre }: ProprietesFormulaire) {
  const { t, i18n } = useTranslation();
  const champType = useId();
  const champValeur = useId();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onSoumettre({ codeType: texte(donnees.get("codeType")), valeur: texte(donnees.get("valeur")) });
  };
  return (
    <form role="search" aria-labelledby={titre} onSubmit={soumettre} noValidate>
      <label htmlFor={champType}>{t("patient.recherche.identifiant.type")}</label>
      <select id={champType} name="codeType" defaultValue="" aria-describedby={estIncomplete ? `${champValeur}-erreur` : undefined}
        aria-invalid={estIncomplete || undefined}>
        <option value="">{t("patient.recherche.identifiant.choisir")}</option>
        {types.map((type) => <option key={type.code} value={type.code}>{libelle(type, i18n.language)}</option>)}
      </select>
      <label htmlFor={champValeur}>{t("patient.recherche.identifiant.valeur")}</label>
      <input id={champValeur} name="valeur" autoComplete="off" spellCheck={false}
        aria-describedby={estIncomplete ? `${champValeur}-erreur` : undefined} aria-invalid={estIncomplete || undefined} />
      {estIncomplete && <p id={`${champValeur}-erreur`} role="alert">{t("patient.recherche.identifiant.incomplet")}</p>}
      <button type="submit">{t("patient.recherche.identifiant.lancer")}</button>
    </form>
  );
}

/**
 * Recherche par valeur exacte d'un identifiant (EF-025, UI-31) : la valeur reste en mémoire et voyage dans le corps de la requête,
 * jamais dans l'URL ni dans un cache (ADR 0006).
 */
export function RechercheParIdentifiant() {
  const { t } = useTranslation();
  const types = useTypesRecherchables();
  const recherche = useRechercheParIdentifiant();
  const [derniere, setDerniere] = useState<IdentifiantRecherche | null>(null);
  const [estIncomplete, setEstIncomplete] = useState(false);
  const titre = useId();
  const lancer = (identifiant: IdentifiantRecherche) => {
    setEstIncomplete(!estIdentifiantRecherchable(identifiant));
    if (!estIdentifiantRecherchable(identifiant)) return;
    setDerniere(identifiant);
    recherche.mutate({ identifiant, page: 1 });
  };
  const changerPage = (page: number) => {
    if (derniere !== null) recherche.mutate({ identifiant: derniere, page });
  };
  return (
    <section aria-labelledby={titre}>
      <h2 id={titre}>{t("patient.recherche.identifiant.titre")}</h2>
      <FormulaireIdentifiant titre={titre} types={types.data ?? []} estIncomplete={estIncomplete} onSoumettre={lancer} />
      {(types.isError || recherche.isError) && <AlerteErreur erreur={types.error ?? recherche.error} />}
      {recherche.data !== undefined && <ResultatsIdentifiant page={recherche.data} onChanger={changerPage} />}
    </section>
  );
}

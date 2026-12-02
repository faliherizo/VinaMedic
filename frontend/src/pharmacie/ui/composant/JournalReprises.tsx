import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useReprises } from "../../application/cas-utilisation/useReprises";
import type { ChoixDose } from "../../domaine/modele/Antimicrobien";
import type { Reprise } from "../../domaine/modele/Reprise";
import { DateLongue } from "./DateLongue";
import { ValeurDdd } from "./ValeurDdd";

interface Proprietes {
  readonly id: string;
  readonly choix: ChoixDose;
}

/** Ce qui a changé : la DDD avant et après (correction), la DDD annulée, ou la fin programmée effacée. */
function Changement({ reprise, choix }: { readonly reprise: Reprise; readonly choix: ChoixDose }) {
  const { t } = useTranslation();
  if (reprise.finAvant !== null) return <>{t("pharmacie.repriseModale.finEffacee")} <DateLongue iso={reprise.finAvant} /></>;
  return (
    <>
      {reprise.avant !== null && <ValeurDdd ddd={reprise.avant} choix={choix} estDatee />}
      {reprise.apres !== null && <> → <ValeurDdd ddd={reprise.apres} choix={choix} /></>}
    </>
  );
}

/** Une entrée : quand, quoi, par qui, pourquoi — en toutes lettres. */
function EntreeReprise({ reprise, choix }: { readonly reprise: Reprise; readonly choix: ChoixDose }) {
  const { t, i18n } = useTranslation();
  const instant = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium", timeStyle: "short" });
  return (
    <li>
      <time dateTime={reprise.le}>{instant.format(new Date(reprise.le))}</time>
      {" — "}{t(`pharmacie.repriseModale.nature.${reprise.nature}`)} : <Changement reprise={reprise} choix={choix} />
      <br />
      {t("pharmacie.repriseModale.motifPar", { motif: reprise.motif,
        auteur: reprise.auteur ?? t("pharmacie.repriseModale.auteurInconnu") })}
    </li>
  );
}

/** Journal des reprises de l'antimicrobien (VM-01-R, EF-34), paginé côté serveur, la plus récente d'abord. */
export function JournalReprises({ id, choix }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const reprises = useReprises(id, page);
  if (reprises.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (reprises.isError) return <AlerteErreur erreur={reprises.error} />;
  if (reprises.data.elements.length === 0) return <p>{t("pharmacie.repriseModale.journalVide")}</p>;
  return (
    <>
      <ul>{reprises.data.elements.map((reprise) => <EntreeReprise key={`${reprise.le}-${reprise.nature}`} reprise={reprise}
        choix={choix} />)}</ul>
      <Pagination page={reprises.data.page} totalPages={reprises.data.totalPages} onChanger={setPage} />
    </>
  );
}

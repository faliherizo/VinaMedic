import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useJournalAcces } from "../../application/cas-utilisation/useJournalAcces";
import type { CriteresJournalAcces, EntreeJournalAcces } from "../../domaine/modele/JournalAcces";
import { criteresDepuisUrl, parametresDesCriteres } from "../../domaine/regle/criteresJournalAcces";
import { FiltresJournalAcces } from "../composant/FiltresJournalAcces";
import { TableauJournalAcces } from "../composant/TableauJournalAcces";
import { VerificationJournalAcces } from "../composant/VerificationJournalAcces";
import { ModaleEntreeJournalAcces } from "../modale/ModaleEntreeJournalAcces";

/**
 * Journal des accès du tenant (EF-34, VM-21) : intégrité de la chaîne d'empreintes à la demande, filtres portés par l'URL,
 * entrées paginées par le serveur, détail d'un maillon en modale. Lecture seule : aucune commande ne modifie le journal.
 */
export function PageJournalAcces() {
  const { t } = useTranslation();
  const [adresse, setAdresse] = useSearchParams();
  const criteres = criteresDepuisUrl(adresse);
  const page = Math.max(1, Number(adresse.get("page") ?? "1") || 1);
  const [detail, setDetail] = useState<EntreeJournalAcces | null>(null);
  const journal = useJournalAcces(criteres, page);
  const etat = (enCours: boolean, total: number | undefined) => {
    if (enCours) return t("commun.chargement");
    return total === 0 ? t("identite.journalAcces.aucune") : "";
  };
  const naviguer = (nouveaux: CriteresJournalAcces, nouvellePage: number) => {
    const parametres = parametresDesCriteres(nouveaux);
    if (nouvellePage > 1) parametres.set("page", String(nouvellePage));
    setAdresse(parametres);
  };
  return (
    <main>
      <h1>{t("identite.journalAcces.titre")}</h1>
      <p>{t("identite.journalAcces.explication")}</p>
      <VerificationJournalAcces />
      <FiltresJournalAcces key={adresse.toString()} criteres={criteres} erreur={journal.error}
        onFiltrer={(nouveaux) => { naviguer(nouveaux, 1); }} />
      {journal.isError && <AlerteErreur erreur={journal.error} />}
      <p role="status">{etat(journal.isPending, journal.data?.total)}</p>
      {journal.data !== undefined && journal.data.total > 0 && (
        <div aria-busy={journal.isFetching}>
          <TableauJournalAcces entrees={journal.data.elements} onDetail={setDetail} />
          <Pagination page={journal.data.page} totalPages={journal.data.totalPages} onChanger={(nouvelle) => { naviguer(criteres, nouvelle); }} />
        </div>
      )}
      {detail !== null && <ModaleEntreeJournalAcces entree={detail} onFermer={() => { setDetail(null); }} />}
    </main>
  );
}

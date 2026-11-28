import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAlertes, usePriorites } from "../../application/cas-utilisation/useAlertes";
import type { Alerte, FiltresAlertes, Priorite } from "../../domaine/modele/Decision";
import { AUCUN_FILTRE, nombreNouvellesDuJour } from "../../domaine/regle/alertes";
import { FiltresDesAlertes } from "../composant/FiltresDesAlertes";
import { type ActionAlerte, TableauAlertes } from "../composant/TableauAlertes";
import { ModaleActionAlerte } from "../modale/ModaleActionAlerte";

interface Proprietes {
  /** `decision.alertes.traiter` : sans elle, la liste est en lecture seule (le serveur refuse de toute façon). */
  readonly peutTraiter: boolean;
}

interface ProprietesListe extends Proprietes {
  readonly filtres: FiltresAlertes;
  readonly priorites: readonly Priorite[];
  readonly onAction: (alerte: Alerte, action: ActionAlerte) => void;
}

/**
 * États de la liste paginée côté serveur : chargement, erreur annoncée, aucune alerte, tableau. Le nombre de nouvelles du jour est
 * annoncé par une région `status` (WCAG 4.1.3), sans déplacer le focus.
 */
function ListeAlertes({ filtres, priorites, peutTraiter, onAction }: ProprietesListe) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const alertes = useAlertes(filtres, page);
  if (alertes.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (alertes.isError) return <AlerteErreur erreur={alertes.error} />;
  if (alertes.data.elements.length === 0) return <p role="status">{t("decision.alertes.aucune")}</p>;
  return (
    <>
      <p role="status">{t("decision.alertes.nouvellesDuJour", { count: nombreNouvellesDuJour(alertes.data.elements) })}</p>
      <TableauAlertes alertes={alertes.data.elements} priorites={priorites} peutTraiter={peutTraiter} onAction={onAction} />
      <Pagination page={alertes.data.page} totalPages={alertes.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Alertes du tenant (VM-10, EF-11) : priorité lisible sans la couleur, nouvelles du jour écrites et annoncées, actions en modale. */
export function PageAlertes({ peutTraiter }: Proprietes) {
  const { t } = useTranslation();
  const [filtres, setFiltres] = useState<FiltresAlertes>(AUCUN_FILTRE);
  const [action, setAction] = useState<{ readonly alerte: Alerte; readonly action: ActionAlerte } | null>(null);
  const priorites = usePriorites();
  return (
    <main>
      <h1>{t("decision.alertes.titre")}</h1>
      <p>{t("decision.alertes.explication")}</p>
      {priorites.isError && <AlerteErreur erreur={priorites.error} />}
      <FiltresDesAlertes filtres={filtres} priorites={priorites.data ?? []} onAppliquer={setFiltres} />
      <ListeAlertes key={JSON.stringify(filtres)} filtres={filtres} priorites={priorites.data ?? []} peutTraiter={peutTraiter}
        onAction={(alerte, nature) => setAction({ alerte, action: nature })} />
      {action !== null && <ModaleActionAlerte alerte={action.alerte} action={action.action} onFermer={() => setAction(null)} />}
    </main>
  );
}

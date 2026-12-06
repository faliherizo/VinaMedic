import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { identifiantCourt } from "../../../commun/domaine/regle/identifiantCourt";
import { enRequete, siPageSuivante } from "../../../commun/domaine/regle/parametresUrl";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAlertes, useOptionsFiltresAlertes, usePriorites } from "../../application/cas-utilisation/useAlertes";
import type { Alerte, FiltresAlertes, OptionsFiltresAlertes, Priorite } from "../../domaine/modele/Decision";
import { filtresAlertesDepuisAdresse, nombreNouvellesDuJour, parametresDesFiltresAlertes } from "../../domaine/regle/alertes";
import { FiltresDesAlertes } from "../composant/FiltresDesAlertes";
import { type ActionAlerte, TableauAlertes } from "../composant/TableauAlertes";
import { ModaleActionAlerte } from "../modale/ModaleActionAlerte";

interface Proprietes {
  /** `decision.alertes.traiter` : sans elle, la liste est en lecture seule (le serveur refuse de toute façon). */
  readonly peutTraiter: boolean;
  /** `intervention.creer` : lien « Intervenir » sur une alerte ouverte (VM-12). */
  readonly peutIntervenir: boolean;
}

interface ProprietesListe extends Proprietes {
  readonly filtres: FiltresAlertes;
  readonly page: number;
  readonly onPage: (page: number) => void;
  readonly priorites: readonly Priorite[];
  readonly onAction: (alerte: Alerte, action: ActionAlerte) => void;
}

/** Message de la région d'état : chargement, aucune alerte, nombre de nouvelles du jour ; rien sur une erreur (annoncée à part). */
function statutDeLaListe(alertes: ReturnType<typeof useAlertes>, t: ReturnType<typeof useTranslation>["t"]): string {
  if (alertes.isPending) return t("commun.chargement");
  if (alertes.isError) return "";
  if (alertes.data.elements.length === 0) return t("decision.alertes.aucune");
  return t("decision.alertes.nouvellesDuJour", { count: nombreNouvellesDuJour(alertes.data.elements) });
}

/**
 * États de la liste paginée côté serveur : chargement, erreur annoncée, aucune alerte, tableau. Une seule région `status`
 * (WCAG 4.1.3), présente dans tous les états et jamais remplacée : un lecteur d'écran annonce chaque changement (chargement, nombre
 * de nouvelles du jour) sans que le focus bouge.
 */
function ListeAlertes({ filtres, page, onPage, priorites, peutTraiter, peutIntervenir, onAction }: ProprietesListe) {
  const { t } = useTranslation();
  const alertes = useAlertes(filtres, page);
  return (
    <>
      <p role="status">{statutDeLaListe(alertes, t)}</p>
      {alertes.isError && <AlerteErreur erreur={alertes.error} />}
      {alertes.isSuccess && alertes.data.elements.length > 0 && (
        <>
          <TableauAlertes alertes={alertes.data.elements} priorites={priorites} peutTraiter={peutTraiter} peutIntervenir={peutIntervenir}
            onAction={onAction} />
          <Pagination page={alertes.data.page} totalPages={alertes.data.totalPages} onChanger={onPage} />
        </>
      )}
    </>
  );
}

const SANS_OPTIONS: OptionsFiltresAlertes = { unites: [], regles: [] };

/** Liste ouverte sur un usager (lien de sa fiche, VM-27) : elle le dit, et rend la liste de tous les usagers d'un geste. */
function BandeauUsager({ patientId, onTousUsagers }: { readonly patientId: string; readonly onTousUsagers: () => void }) {
  const { t } = useTranslation();
  return (
    <div className="actions">
      <p>{t("decision.alertes.usagerFiltre", { usager: identifiantCourt(patientId) })}</p>
      <button type="button" onClick={onTousUsagers}>{t("decision.alertes.tousUsagers")}</button>
    </div>
  );
}

/** Filtres et page portés par l'adresse (VM-26) : un rechargement ou un lien partagé rend la même liste, page comprise. */
function useFiltresDeLAdresse() {
  const [adresse, setAdresse] = useSearchParams();
  const { filtres, page } = filtresAlertesDepuisAdresse(adresse);
  const naviguer = (nouveaux: FiltresAlertes, nouvellePage: number) => {
    setAdresse(enRequete([...parametresDesFiltresAlertes(nouveaux), ...siPageSuivante(nouvellePage)]));
  };
  return { filtres, page, appliquer: (nouveaux: FiltresAlertes) => { naviguer(nouveaux, 1); },
    changerDePage: (nouvelle: number) => { naviguer(filtres, nouvelle); } };
}

/**
 * Alertes du tenant (VM-10, EF-11) : priorité lisible sans la couleur, nouvelles du jour écrites et annoncées, actions en modale ;
 * filtres combinés portés par l'adresse (EF-04, VM-26), dont l'usager ouvert depuis sa fiche (VM-27).
 */
export function PageAlertes({ peutTraiter, peutIntervenir }: Proprietes) {
  const { t } = useTranslation();
  const { filtres, page, appliquer, changerDePage } = useFiltresDeLAdresse();
  const [action, setAction] = useState<{ readonly alerte: Alerte; readonly action: ActionAlerte } | null>(null);
  const priorites = usePriorites();
  const options = useOptionsFiltresAlertes();
  return (
    <main>
      <h1>{t("decision.alertes.titre")}</h1>
      <p>{t("decision.alertes.explication")}</p>
      {priorites.isError && <AlerteErreur erreur={priorites.error} />}
      {options.isError && <AlerteErreur erreur={options.error} />}
      {filtres.patientId !== "" && <BandeauUsager patientId={filtres.patientId} onTousUsagers={() => { appliquer({ ...filtres, patientId: "" }); }} />}
      <FiltresDesAlertes key={JSON.stringify(filtres)} filtres={filtres} priorites={priorites.data ?? []}
        options={options.data ?? SANS_OPTIONS} onAppliquer={appliquer} />
      <ListeAlertes filtres={filtres} page={page} onPage={changerDePage} priorites={priorites.data ?? []} peutTraiter={peutTraiter}
        peutIntervenir={peutIntervenir} onAction={(alerte, nature) => setAction({ alerte, action: nature })} />
      {action !== null && <ModaleActionAlerte alerte={action.alerte} action={action.action} onFermer={() => setAction(null)} />}
    </main>
  );
}

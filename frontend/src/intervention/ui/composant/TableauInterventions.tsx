import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { Intervention } from "../../domaine/modele/Intervention";
import { jourLisible, libelleValeur } from "../../domaine/regle/interventions";

export type ActionIntervention = "historique" | "suivi" | "correction";

interface Proprietes {
  readonly interventions: readonly Intervention[];
  readonly peutModifier: boolean;
  readonly onAction: (intervention: Intervention, action: ActionIntervention) => void;
}

/** Contexte qui nomme une intervention dans un bouton ou un titre (WCAG 2.4.6) : son type et son jour. */
export function useContexteIntervention(): (intervention: Intervention) => string {
  const { t, i18n } = useTranslation();
  return (intervention) => t("intervention.contexte", { type: libelleValeur(intervention.type, i18n.language),
    date: jourLisible(intervention.du, i18n.language) });
}

function Actions({ intervention, peutModifier, onAction }: Omit<Proprietes, "interventions"> & { readonly intervention: Intervention }) {
  const { t } = useTranslation();
  const contexte = useContexteIntervention()(intervention);
  return (
    <div className="actions">
      <button type="button" onClick={() => onAction(intervention, "historique")}>{t("intervention.actions.historique", { contexte })}</button>
      <Link className="bouton" to={`/antibiogouvernance/interventions/${encodeURIComponent(intervention.id)}/notes`}>
        {t("intervention.actions.notes", { contexte })}</Link>
      {peutModifier && <>
        <button type="button" onClick={() => onAction(intervention, "suivi")}>{t("intervention.actions.suivre", { contexte })}</button>
        <button type="button" onClick={() => onAction(intervention, "correction")}>{t("intervention.actions.corriger", { contexte })}</button>
      </>}
    </div>
  );
}

/** Interventions de la page (EF-13) : jour, type, recommandation, résultat écrit en texte (« en attente » sans résultat), suivi. */
export function TableauInterventions({ interventions, peutModifier, onAction }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <table>
      <caption>{t("intervention.page.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("intervention.colonnes.du")}</th><th scope="col">{t("intervention.colonnes.type")}</th>
          <th scope="col">{t("intervention.colonnes.recommandation")}</th><th scope="col">{t("intervention.colonnes.resultat")}</th>
          <th scope="col">{t("intervention.colonnes.dernierSuivi")}</th><th scope="col">{t("intervention.colonnes.par")}</th>
          <th scope="col">{t("intervention.colonnes.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {interventions.map((intervention) => (
          <tr key={intervention.id}>
            <td>{jourLisible(intervention.du, i18n.language)}</td>
            <td>{libelleValeur(intervention.type, i18n.language)}</td>
            <td>{intervention.recommandation}</td>
            <td>{intervention.resultat === null ? t("intervention.enAttente") : libelleValeur(intervention.resultat, i18n.language)}</td>
            <td>{intervention.dernierSuiviDu === null ? t("intervention.aucunSuivi") : jourLisible(intervention.dernierSuiviDu, i18n.language)}</td>
            <td>{intervention.consigneePar ?? t("intervention.autrePersonne")}</td>
            <td><Actions intervention={intervention} peutModifier={peutModifier} onAction={onAction} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

import { useId } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { identifiantCourt } from "../../../commun/domaine/regle/identifiantCourt";
import { LieuDeLUsager } from "../../../commun/ui/composant/LieuDeLUsager";
import type { Intervention } from "../../domaine/modele/Intervention";
import { jourLisible, libelleValeur } from "../../domaine/regle/interventions";

export type ActionIntervention = "historique" | "suivi" | "correction";

/** Tabulation : la région défilante reçoit le focus pour défiler au clavier (WCAG 2.1.1). */
const REGION_DEFILANTE_FOCALISABLE = 0;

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

type ProprietesLigne = Omit<Proprietes, "interventions"> & { readonly intervention: Intervention };

/** Une intervention : l'usager est désigné par son identifiant court (règle 11), lien vers sa fiche, puis son lieu (VM-27). */
function LigneIntervention({ intervention, ...actions }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const usager = identifiantCourt(intervention.patientId);
  return (
    <tr>
      <td>{jourLisible(intervention.du, i18n.language)}</td>
      <td>
        <Link to={`/patients/${encodeURIComponent(intervention.patientId)}`}>{t("intervention.ficheUsager", { usager })}</Link>
        <br /><LieuDeLUsager lieu={intervention.lieu} />
      </td>
      <td>{libelleValeur(intervention.type, i18n.language)}</td>
      <td>{intervention.recommandation}</td>
      <td>{intervention.resultat === null ? t("intervention.enAttente") : libelleValeur(intervention.resultat, i18n.language)}</td>
      <td>{intervention.dernierSuiviDu === null ? t("intervention.aucunSuivi") : jourLisible(intervention.dernierSuiviDu, i18n.language)}</td>
      <td>{intervention.consigneePar ?? t("intervention.autrePersonne")}</td>
      <td><Actions intervention={intervention} {...actions} /></td>
    </tr>
  );
}

/**
 * Interventions de la page (EF-13) : jour, usager et lieu (VM-27, EF-17), type, recommandation, résultat écrit en texte (« en
 * attente » sans résultat), suivi ; défilement horizontal contenu dans sa région focalisable (la page ne défile jamais latéralement).
 */
export function TableauInterventions({ interventions, ...proprietes }: Proprietes) {
  const { t } = useTranslation();
  const titre = useId();
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="tableau-interventions">
        <caption id={titre}>{t("intervention.page.tableau")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("intervention.colonnes.du")}</th><th scope="col">{t("intervention.colonnes.usagerLieu")}</th>
            <th scope="col">{t("intervention.colonnes.type")}</th><th scope="col">{t("intervention.colonnes.recommandation")}</th>
            <th scope="col">{t("intervention.colonnes.resultat")}</th><th scope="col">{t("intervention.colonnes.dernierSuivi")}</th>
            <th scope="col">{t("intervention.colonnes.par")}</th><th scope="col">{t("intervention.colonnes.actions")}</th>
          </tr>
        </thead>
        <tbody>{interventions.map((intervention) => <LigneIntervention key={intervention.id} intervention={intervention} {...proprietes} />)}</tbody>
      </table>
    </div>
  );
}

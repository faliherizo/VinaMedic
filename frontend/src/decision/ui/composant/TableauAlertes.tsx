import { useId } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { identifiantCourt } from "../../../commun/domaine/regle/identifiantCourt";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { LieuDeLUsager } from "../../../commun/ui/composant/LieuDeLUsager";
import { actionsPermises, libellePriorite } from "../../domaine/regle/alertes";
import type { Alerte, Priorite } from "../../domaine/modele/Decision";

export type ActionAlerte = "vue" | "report" | "impertinence";

/** Tabulation : la région défilante reçoit le focus pour défiler au clavier (WCAG 2.1.1). */
const REGION_DEFILANTE_FOCALISABLE = 0;

interface Proprietes {
  readonly alertes: readonly Alerte[];
  readonly priorites: readonly Priorite[];
  readonly peutTraiter: boolean;
  /** `intervention.creer` : une alerte ouverte propose d'y répondre par une intervention (VM-12). */
  readonly peutIntervenir: boolean;
  readonly onAction: (alerte: Alerte, action: ActionAlerte) => void;
}

/** Actions d'une ligne, chacune nommée par la règle (le même libellé ne se répète pas sans contexte, WCAG 2.4.6). */
function Actions({ alerte, peutTraiter, peutIntervenir, onAction }: Omit<Proprietes, "alertes" | "priorites"> & { readonly alerte: Alerte }) {
  const { t, i18n } = useTranslation();
  const regle = libelleTraduit(alerte.regle.libelles, i18n.language, alerte.regle.code);
  const permises = actionsPermises(alerte);
  return (
    <div className="actions">
      <Link to={`/patients/${encodeURIComponent(alerte.patientId)}`}>{t("decision.alertes.ouvrirUsager", { regle })}</Link>
      {peutIntervenir && permises.report && (
        <Link to={`/antibiogouvernance/interventions?${new URLSearchParams({ patientId: alerte.patientId, alerteId: alerte.id }).toString()}`}>
          {t("decision.alertes.intervenir", { regle })}</Link>)}
      {peutTraiter && permises.vue && (
        <button type="button" onClick={() => onAction(alerte, "vue")}>{t("decision.alertes.marquerVue", { regle })}</button>)}
      {peutTraiter && permises.report && (
        <button type="button" onClick={() => onAction(alerte, "report")}>{t("decision.alertes.reporter", { regle })}</button>)}
      {peutTraiter && permises.impertinence && (
        <button type="button" onClick={() => onAction(alerte, "impertinence")}>{t("decision.alertes.impertinente", { regle })}</button>)}
    </div>
  );
}

/** État lisible sans la couleur (WCAG 1.4.1) : « Nouvelle » est écrit, la date d'un report aussi. */
export function EtatDeLAlerte({ alerte }: { readonly alerte: Alerte }) {
  const { t, i18n } = useTranslation();
  const date = alerte.reporteeAu === null ? null
    : new Intl.DateTimeFormat(i18n.language, { dateStyle: "long", timeZone: "UTC" }).format(new Date(`${alerte.reporteeAu}T00:00:00Z`));
  return (
    <>
      {alerte.estNouvelleDuJour ? <strong className="etiquette-nouvelle">{t("decision.alertes.nouvelle")}</strong>
        : t(`decision.etat.${alerte.etat}`)}
      {date !== null && <><br />{t("decision.alertes.reporteeAu", { date })}</>}
    </>
  );
}

/** Règle de l'alerte, et « Avertissement de prescription » pour un avertissement (EF-29). */
export function RegleDeLAlerte({ alerte }: { readonly alerte: Alerte }) {
  const { t, i18n } = useTranslation();
  return (
    <>
      {libelleTraduit(alerte.regle.libelles, i18n.language, alerte.regle.code)}
      {alerte.nature === "AVERTISSEMENT" && <><br />{t("decision.alertes.avertissement")}</>}
    </>
  );
}

type ProprietesLigne = Omit<Proprietes, "alertes"> & { readonly alerte: Alerte };

/** Une alerte : l'usager est désigné par son identifiant court, jamais par un identifiant nominatif (règle 11), suivi de son lieu. */
function LigneAlerte({ alerte, priorites, ...actions }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  return (
    <tr>
      <td>{t("decision.alertes.rang", { rang: alerte.priorite.rang, libelle: libellePriorite(alerte.priorite, priorites, i18n.language) })}</td>
      <td>{identifiantCourt(alerte.patientId)}<br /><LieuDeLUsager lieu={alerte.lieu} /></td>
      <td><RegleDeLAlerte alerte={alerte} /></td>
      <td>{t(alerte.motif.code, alerte.motif.arguments)}</td>
      <td>{libelleTraduit(alerte.suggestion, i18n.language, "")}</td>
      <td><EtatDeLAlerte alerte={alerte} /></td>
      <td><Actions alerte={alerte} {...actions} /></td>
    </tr>
  );
}

/**
 * Alertes de la page (EF-11) : priorité (rang et libellé), usager et lieu (VM-27, EF-17), règle et nature, motif traduit, suggestion,
 * état, actions ; défilement horizontal contenu dans sa région focalisable (la page ne défile jamais latéralement).
 */
export function TableauAlertes({ alertes, ...proprietes }: Proprietes) {
  const { t } = useTranslation();
  const titre = useId();
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="tableau-alertes">
        <caption id={titre}>{t("decision.alertes.tableau")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("decision.alertes.priorite")}</th><th scope="col">{t("decision.alertes.usagerLieu")}</th>
            <th scope="col">{t("decision.alertes.regle")}</th><th scope="col">{t("decision.alertes.motif")}</th>
            <th scope="col">{t("decision.alertes.suggestion")}</th><th scope="col">{t("decision.alertes.etat")}</th>
            <th scope="col">{t("decision.alertes.actions")}</th>
          </tr>
        </thead>
        <tbody>{alertes.map((alerte) => <LigneAlerte key={alerte.id} alerte={alerte} {...proprietes} />)}</tbody>
      </table>
    </div>
  );
}

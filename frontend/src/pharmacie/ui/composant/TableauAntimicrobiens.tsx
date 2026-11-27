import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Antimicrobien } from "../../domaine/modele/Antimicrobien";
import { changementPropose } from "../../domaine/regle/surveillance";
import { ValeurDdd } from "./ValeurDdd";

/** Action demandée sur une ligne. */
export type ActionAntimicrobien = "modification" | "ddd" | "surveillance";

interface Proprietes {
  readonly antimicrobiens: readonly Antimicrobien[];
  readonly onAction: (antimicrobien: Antimicrobien, action: ActionAntimicrobien) => void;
}

interface ProprietesLigne {
  readonly antimicrobien: Antimicrobien;
  readonly onAction: Proprietes["onAction"];
}

/** Une molécule : l'état de surveillance est écrit en toutes lettres, jamais porté par la seule couleur ; chaque action la nomme. */
function LigneAntimicrobien({ antimicrobien, onAction }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const { code } = antimicrobien;
  return (
    <tr>
      <td>
        {`${code} — ${libelleTraduit(antimicrobien.libelles, i18n.language, code)}`}
        <br />
        {t("pharmacie.abreviee", { abreviation: antimicrobien.abreviation })}
      </td>
      <td>{t("pharmacie.atc", { code: antimicrobien.codeAtc, classe: antimicrobien.classeAtc })}</td>
      <td>
        {antimicrobien.dddEnVigueur.length === 0 ? t("pharmacie.ddd.aucune") : (
          <ul>{antimicrobien.dddEnVigueur.map((ddd) => <li key={ddd.voie}><ValeurDdd ddd={ddd} /></li>)}</ul>
        )}
      </td>
      <td>{t(antimicrobien.estSousSurveillance ? "pharmacie.etat.surveille" : "pharmacie.etat.nonSurveille")}</td>
      <td>
        <div className="actions">
          <button type="button" onClick={() => onAction(antimicrobien, "modification")}>{t("pharmacie.action.modifier", { code })}</button>
          <button type="button" onClick={() => onAction(antimicrobien, "ddd")}>{t("pharmacie.action.ddd", { code })}</button>
          <button type="button" onClick={() => onAction(antimicrobien, "surveillance")}>
            {t(`pharmacie.action.${changementPropose(antimicrobien)}`, { code })}
          </button>
        </div>
      </td>
    </tr>
  );
}

/** Référentiel des antimicrobiens (VM-01) : DDD et état de surveillance du jour, calculés par le serveur. */
export function TableauAntimicrobiens({ antimicrobiens, onAction }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{t("pharmacie.libelleTableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("pharmacie.colonne.antimicrobien")}</th>
          <th scope="col">{t("pharmacie.colonne.atc")}</th>
          <th scope="col">{t("pharmacie.colonne.ddd")}</th>
          <th scope="col">{t("pharmacie.colonne.surveillance")}</th>
          <th scope="col">{t("pharmacie.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {antimicrobiens.map((antimicrobien) => <LigneAntimicrobien key={antimicrobien.id} antimicrobien={antimicrobien} onAction={onAction} />)}
      </tbody>
    </table>
  );
}

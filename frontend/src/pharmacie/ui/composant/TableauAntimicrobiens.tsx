import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Antimicrobien, ChoixDose } from "../../domaine/modele/Antimicrobien";
import { changementPropose } from "../../domaine/regle/surveillance";
import { ValeurDdd } from "./ValeurDdd";

/** Action demandée sur une ligne. */
export type ActionAntimicrobien = "modification" | "ddd" | "surveillance";

interface Proprietes {
  readonly antimicrobiens: readonly Antimicrobien[];
  readonly choix: ChoixDose;
  /** Sans `pharmacie.administrer`, aucune action d'écriture n'est proposée. */
  readonly peutAdministrer: boolean;
  readonly onAction: (antimicrobien: Antimicrobien, action: ActionAntimicrobien) => void;
}

type ProprietesLigne = Omit<Proprietes, "antimicrobiens"> & { readonly antimicrobien: Antimicrobien };

/** Commandes d'une ligne ; chacune nomme la molécule visée (noms accessibles distincts). */
function Actions({ antimicrobien, onAction }: Pick<ProprietesLigne, "antimicrobien" | "onAction">) {
  const { t } = useTranslation();
  const { code } = antimicrobien;
  return (
    <div className="actions">
      <button type="button" onClick={() => onAction(antimicrobien, "modification")}>{t("pharmacie.action.modifier", { code })}</button>
      <button type="button" onClick={() => onAction(antimicrobien, "ddd")}>{t("pharmacie.action.ddd", { code })}</button>
      <button type="button" onClick={() => onAction(antimicrobien, "surveillance")}>
        {t(`pharmacie.action.${changementPropose(antimicrobien)}`, { code })}
      </button>
    </div>
  );
}

/** Une molécule : l'état de surveillance est écrit en toutes lettres, jamais porté par la seule couleur. */
function LigneAntimicrobien({ antimicrobien, choix, peutAdministrer, onAction }: ProprietesLigne) {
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
          <ul>{antimicrobien.dddEnVigueur.map((ddd) => <li key={ddd.voie}><ValeurDdd ddd={ddd} choix={choix} /></li>)}</ul>
        )}
      </td>
      <td>{t(antimicrobien.estSousSurveillance ? "pharmacie.etat.surveille" : "pharmacie.etat.nonSurveille")}</td>
      {peutAdministrer && <td><Actions antimicrobien={antimicrobien} onAction={onAction} /></td>}
    </tr>
  );
}

/** Référentiel des antimicrobiens (VM-01) : DDD et état de surveillance du jour, calculés par le serveur. */
export function TableauAntimicrobiens({ antimicrobiens, choix, peutAdministrer, onAction }: Proprietes) {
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
          {peutAdministrer && <th scope="col">{t("pharmacie.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {antimicrobiens.map((antimicrobien) => (
          <LigneAntimicrobien key={antimicrobien.id} antimicrobien={antimicrobien} choix={choix} peutAdministrer={peutAdministrer}
            onAction={onAction} />
        ))}
      </tbody>
    </table>
  );
}

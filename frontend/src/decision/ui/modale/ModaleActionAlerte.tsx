import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireDecision } from "../../application/cas-utilisation/useEcrireDecision";
import { useRelireAlerte } from "../../application/cas-utilisation/useRelire";
import type { Alerte } from "../../domaine/modele/Decision";
import { aujourdhui, lendemain } from "../../domaine/regle/alertes";
import type { ActionAlerte } from "../composant/TableauAlertes";

interface Proprietes {
  readonly alerte: Alerte;
  readonly action: ActionAlerte;
  readonly onFermer: () => void;
}

/**
 * Action sur une alerte (EF-11), confirmée en modale native : vue, report à une date (demain par défaut), impertinence avec son
 * motif. Version lue envoyée (ADR 0040) : une version dépassée est annoncée en nommant l'auteur ; la version courante se recharge
 * sans effacer la saisie.
 */
export function ModaleActionAlerte({ alerte, action, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const [version, setVersion] = useState(alerte.version);
  const [relue, setRelue] = useState(false);
  const regle = libelleTraduit(alerte.regle.libelles, i18n.language, alerte.regle.code);
  const ecriture = useEcrireDecision((gateway, formulaire: FormData) => {
    if (action === "report") return gateway.reporter(alerte.id, valeurDuChamp(formulaire, "jusquAu"), version);
    if (action === "impertinence") return gateway.declarerImpertinente(alerte.id, valeurDuChamp(formulaire, "motif"), version);
    return gateway.marquerVue(alerte.id, version);
  });
  const relecture = useRelireAlerte(alerte.id);
  const conflit = ecriture.error instanceof ErreurApi ? ecriture.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRelue(false);
    ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => {
    relecture.mutate(undefined, { onSuccess: (courante) => { setVersion(courante.version); setRelue(true); ecriture.reset(); } });
  };
  return (
    <ModaleDialogue titre={t(`decision.action.${action}.titre`, { regle })} onFermer={onFermer}>
      <p>{t(`decision.action.${action}.explication`)}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={relecture.isPending} onRecharger={recharger} />}
      {ecriture.isError && conflit === null && <AlerteErreur erreur={ecriture.error} />}
      {relecture.isError && <AlerteErreur erreur={relecture.error} />}
      <div role="status">{relue && <p>{t("commun.conflit.recharge")}</p>}</div>
      <form onSubmit={soumettre} noValidate>
        {action === "report" && <ChampFormulaire libelle={t("decision.action.report.date")} nom="jusquAu" type="date"
          erreur={ecriture.error} valeurInitiale={lendemain(aujourdhui(new Date()))} />}
        {action === "impertinence" && <ChampFormulaire libelle={t("decision.action.impertinence.motif")} nom="motif"
          erreur={ecriture.error} />}
        <button type="submit" disabled={ecriture.isPending}>{t(`decision.action.${action}.confirmer`)}</button>
      </form>
    </ModaleDialogue>
  );
}

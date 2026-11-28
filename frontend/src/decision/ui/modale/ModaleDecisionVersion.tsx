import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireDecision } from "../../application/cas-utilisation/useEcrireDecision";
import { useRelireRegle } from "../../application/cas-utilisation/useRelire";
import type { RegleDepistage, VersionRegle } from "../../domaine/modele/Decision";

export type DecisionSurVersion = "approbation" | "refus";

interface Proprietes {
  readonly regle: RegleDepistage;
  readonly version: VersionRegle;
  readonly decision: DecisionSurVersion;
  readonly onFermer: () => void;
}

/**
 * Décision sur un brouillon (P6, quatre yeux) : approbation confirmée, ou refus motivé. Le serveur refuse l'approbation par l'auteur
 * du brouillon ; une version dépassée est annoncée en nommant l'auteur, et se recharge.
 */
export function ModaleDecisionVersion({ regle, version, decision, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [lue, setLue] = useState(regle.version);
  const relecture = useRelireRegle(regle.id);
  const ecriture = useEcrireDecision((gateway, formulaire: FormData) => (decision === "approbation"
    ? gateway.approuverVersion(regle.id, version.numero, lue)
    : gateway.refuserVersion(regle.id, version.numero, valeurDuChamp(formulaire, "motif"), lue)));
  const conflit = ecriture.error instanceof ErreurApi ? ecriture.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => relecture.mutate(undefined, { onSuccess: (relue) => { setLue(relue.version); ecriture.reset(); } });
  const titre = decision === "approbation" ? "decision.decisionVersion.titreApprobation" : "decision.decisionVersion.titreRefus";
  return (
    <ModaleDialogue titre={t(titre, { numero: version.numero, code: regle.code })} onFermer={onFermer}>
      <p>{decision === "approbation" ? t("decision.decisionVersion.explicationApprobation", { date: version.effetDu })
        : t("decision.decisionVersion.explicationRefus")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={relecture.isPending} onRecharger={recharger} />}
      {ecriture.isError && conflit === null && <AlerteErreur erreur={ecriture.error} />}
      <form onSubmit={soumettre} noValidate>
        {decision === "refus" && <ChampFormulaire libelle={t("decision.decisionVersion.motif")} nom="motif" erreur={ecriture.error} />}
        <button type="submit" disabled={ecriture.isPending}>
          {decision === "approbation" ? t("decision.decisionVersion.approuver") : t("decision.decisionVersion.refuser")}
        </button>
      </form>
    </ModaleDialogue>
  );
}

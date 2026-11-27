import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDemasquage } from "../../application/cas-utilisation/useDemasquage";

interface Proprietes {
  readonly patient: string;
  readonly identifiant: string;
  readonly libelle: string;
  readonly onFermer: () => void;
}

/**
 * Démasquage audité (EF-026) : motif saisi, avertissement de journalisation ; la valeur disparaît à la fermeture. Un motif refusé est
 * signalé sous le champ (WCAG 3.3.1, défaut D-01).
 */
export function ModaleDemasquage({ patient, identifiant, libelle, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const champMotif = useId();
  const [motif, setMotif] = useState("");
  const demasquage = useDemasquage();
  const codeMotif = demasquage.error instanceof ErreurApi ? demasquage.error.erreurDuChamp("motif") : undefined;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    demasquage.mutate({ patient, identifiant, motif });
  };
  return (
    <ModaleDialogue titre={t("patient.demasquage.titre", { type: libelle })} onFermer={onFermer}>
      <p>{t("patient.demasquage.avertissement")}</p>
      <form onSubmit={soumettre}>
        <label htmlFor={champMotif}>{t("patient.demasquage.motif")}</label>
        <textarea id={champMotif} value={motif} onChange={(evenement) => setMotif(evenement.target.value)}
          aria-invalid={codeMotif !== undefined} aria-describedby={codeMotif === undefined ? undefined : `${champMotif}-erreur`} />
        {codeMotif !== undefined && <p id={`${champMotif}-erreur`} className="erreur-champ">{t(`commun.erreur.${codeMotif}`)}</p>}
        <button type="submit" disabled={demasquage.isPending}>
          {t("patient.demasquage.confirmer")}
        </button>
      </form>
      {demasquage.isError && <AlerteErreur erreur={demasquage.error} />}
      {demasquage.data !== undefined && (
        <p>
          <span>{t("patient.demasquage.valeur")}</span> <output>{demasquage.data}</output>
        </p>
      )}
    </ModaleDialogue>
  );
}

import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireAntimicrobien } from "../../application/cas-utilisation/useEcrireAntimicrobien";
import type { NouvelAntimicrobien } from "../../domaine/modele/Antimicrobien";
import { enMajuscules } from "../../domaine/regle/saisie";
import { ChampsDescription, lireDescription } from "../composant/ChampsDescription";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Ajout d'un antimicrobien au référentiel (VM-01, CA-1) ; se ferme une fois l'antimicrobien enregistré. */
export function ModaleNouvelAntimicrobien({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useEcrireAntimicrobien((gateway, nouvel: NouvelAntimicrobien) => gateway.creerAntimicrobien(nouvel));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({ code: enMajuscules(valeurDuChamp(donnees, "code")), ...lireDescription(donnees) }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("pharmacie.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("pharmacie.champ.code")} aide={t("pharmacie.champ.aideCode")} nom="code" erreur={creation.error} />
        <ChampsDescription erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("pharmacie.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

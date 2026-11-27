import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireAntimicrobien } from "../../application/cas-utilisation/useEcrireAntimicrobien";
import type { Antimicrobien, DescriptionSaisie } from "../../domaine/modele/Antimicrobien";
import { ChampsDescription, lireDescription } from "../composant/ChampsDescription";

interface Proprietes {
  readonly antimicrobien: Antimicrobien;
  readonly onFermer: () => void;
}

/** Description préremplie de l'antimicrobien ; le code ne change pas (VM-01, CA-2 ; EF-02). */
export function ModaleModificationAntimicrobien({ antimicrobien, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const modification = useEcrireAntimicrobien((gateway, description: DescriptionSaisie) =>
    gateway.modifierAntimicrobien(antimicrobien.id, description));
  const initiale: DescriptionSaisie = {
    libelleFrancais: antimicrobien.libelles["fr-CA"] ?? "", libelleAnglais: antimicrobien.libelles["en-CA"] ?? "",
    abreviation: antimicrobien.abreviation, codeAtc: antimicrobien.codeAtc,
  };
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    modification.mutate(lireDescription(new FormData(evenement.currentTarget)), { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("pharmacie.modification.titre", { code: antimicrobien.code })} onFermer={onFermer}>
      <p>{t("pharmacie.modification.explication", { code: antimicrobien.code })}</p>
      {modification.isError && <AlerteErreur erreur={modification.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampsDescription erreur={modification.error} initiale={initiale} />
        <button type="submit" disabled={modification.isPending}>{t("pharmacie.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

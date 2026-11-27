import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireAntimicrobien } from "../../application/cas-utilisation/useEcrireAntimicrobien";
import { useRechargerAntimicrobien } from "../../application/cas-utilisation/useRechargerAntimicrobien";
import type { Antimicrobien, DescriptionSaisie } from "../../domaine/modele/Antimicrobien";
import { ChampsDescription, lireDescription } from "../composant/ChampsDescription";
import { RappelVersionCourante } from "../composant/RappelVersionCourante";

interface Proprietes {
  readonly antimicrobien: Antimicrobien;
  readonly onFermer: () => void;
}

/**
 * Description préremplie de l'antimicrobien ; le code ne change pas (VM-01, CA-2 ; EF-02). Édition concurrente (CA-5, ADR 0040) :
 * la version lue accompagne l'enregistrement ; si une autre personne a écrit entre-temps, l'alerte commune la nomme et propose de
 * recharger la version courante, rappelée jusqu'à l'enregistrement suivant ; la saisie n'est jamais effacée.
 */
export function ModaleModificationAntimicrobien({ antimicrobien, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [version, setVersion] = useState(antimicrobien.version);
  const [rappel, setRappel] = useState<Antimicrobien | null>(null);
  const modification = useEcrireAntimicrobien((gateway, description: DescriptionSaisie) =>
    gateway.modifierAntimicrobien(antimicrobien.id, description, version));
  const rechargement = useRechargerAntimicrobien(antimicrobien.id);
  const conflit = modification.error instanceof ErreurApi ? modification.error.conflit : null;
  const initiale: DescriptionSaisie = {
    libelleFrancais: antimicrobien.libelles["fr-CA"] ?? "", libelleAnglais: antimicrobien.libelles["en-CA"] ?? "",
    abreviation: antimicrobien.abreviation, codeAtc: antimicrobien.codeAtc,
  };
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRappel(null);
    modification.mutate(lireDescription(new FormData(evenement.currentTarget)), { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relu) => { setVersion(relu.version); setRappel(relu); modification.reset(); } });
  };
  const texteRappel = rappel === null ? null : t("pharmacie.modification.versionCourante", {
    francais: rappel.libelles["fr-CA"] ?? "", abreviation: rappel.abreviation, codeAtc: rappel.codeAtc,
  });
  return (
    <ModaleDialogue titre={t("pharmacie.modification.titre", { code: antimicrobien.code })} onFermer={onFermer}>
      <p>{t("pharmacie.modification.explication", { code: antimicrobien.code })}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {modification.isError && conflit === null && <AlerteErreur erreur={modification.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      <RappelVersionCourante texte={texteRappel} />
      <form onSubmit={soumettre} noValidate>
        <ChampsDescription erreur={modification.error} initiale={initiale} />
        <button type="submit" disabled={modification.isPending}>{t("pharmacie.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

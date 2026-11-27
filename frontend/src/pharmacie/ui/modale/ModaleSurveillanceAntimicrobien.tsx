import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireAntimicrobien } from "../../application/cas-utilisation/useEcrireAntimicrobien";
import type { Antimicrobien, PeriodeSurveillance } from "../../domaine/modele/Antimicrobien";
import { changementPropose } from "../../domaine/regle/surveillance";
import { DateLongue } from "../composant/DateLongue";

interface Proprietes {
  readonly antimicrobien: Antimicrobien;
  readonly onFermer: () => void;
}

const TEXTES = {
  placement: { titre: "pharmacie.surveillanceModale.titrePlacement", explication: "pharmacie.surveillanceModale.explicationPlacement",
    confirmer: "pharmacie.surveillanceModale.confirmerPlacement" },
  retrait: { titre: "pharmacie.surveillanceModale.titreRetrait", explication: "pharmacie.surveillanceModale.explicationRetrait",
    confirmer: "pharmacie.surveillanceModale.confirmerRetrait" },
};

/** Une période écrite en toutes lettres, dates dans la langue de l'interface. */
function Periode({ periode }: { readonly periode: PeriodeSurveillance }) {
  const { t } = useTranslation();
  if (periode.fin === null) return <>{t("pharmacie.surveillanceModale.depuis")} <DateLongue iso={periode.debut} /></>;
  return (
    <>
      {t("pharmacie.surveillanceModale.du")} <DateLongue iso={periode.debut} /> {t("pharmacie.surveillanceModale.au")}{" "}
      <DateLongue iso={periode.fin} /> {t("pharmacie.surveillanceModale.exclu")}
    </>
  );
}

/** Historique des périodes et confirmation datée d'une entrée ou d'une sortie de surveillance (VM-01, CA-4 ; EF-24). */
export function ModaleSurveillanceAntimicrobien({ antimicrobien, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const changement = changementPropose(antimicrobien);
  const textes = TEXTES[changement];
  const mutation = useEcrireAntimicrobien((gateway, date: string) => gateway.changerSurveillance(antimicrobien.id, changement, date));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    mutation.mutate(valeurDuChamp(new FormData(evenement.currentTarget), "effetDu"), { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t(textes.titre, { code: antimicrobien.code })} onFermer={onFermer}>
      <p>{t(textes.explication)}</p>
      <h3>{t("pharmacie.surveillanceModale.historique")}</h3>
      {antimicrobien.surveillances.length === 0 ? <p>{t("pharmacie.surveillanceModale.aucune")}</p> : (
        <ul>{antimicrobien.surveillances.map((periode) => <li key={periode.debut}><Periode periode={periode} /></li>)}</ul>
      )}
      {mutation.isError && <AlerteErreur erreur={mutation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("pharmacie.champ.date")} aide={t("pharmacie.champ.aideEffetDu")} nom="effetDu" type="date"
          erreur={mutation.error} />
        <button type="submit" disabled={mutation.isPending}>{t(textes.confirmer)}</button>
      </form>
    </ModaleDialogue>
  );
}

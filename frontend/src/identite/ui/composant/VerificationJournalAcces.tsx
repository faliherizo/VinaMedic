import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useVerificationJournalAcces } from "../../application/cas-utilisation/useJournalAcces";
import type { VerificationJournalAcces as VerificationJournalAccesResultat } from "../../domaine/modele/JournalAcces";

const classe = (resultat: VerificationJournalAccesResultat | undefined) => {
  if (resultat === undefined) return undefined;
  return resultat.estIntegre ? "statut-integre" : "statut-altere";
};

/** Intégrité du journal des accès à la demande (EF-34) : intègre (maillons vérifiés), ou premier rang altéré, annoncé dans une
 * région de statut toujours présente pour que les lecteurs d'écran la suivent. */
export function VerificationJournalAcces() {
  const { t } = useTranslation();
  const verification = useVerificationJournalAcces();
  const annonce = () => {
    if (verification.isFetching) return t("commun.chargement");
    if (verification.data === undefined) return "";
    return verification.data.estIntegre ? t("identite.journalAcces.verification.integre", { count: verification.data.maillons })
      : t("identite.journalAcces.verification.altere", { rang: verification.data.premierRangAltere });
  };
  return (
    <section aria-labelledby="titre-verification-acces">
      <h2 id="titre-verification-acces">{t("identite.journalAcces.verification.titre")}</h2>
      <p>{t("identite.journalAcces.verification.explication")}</p>
      <button type="button" onClick={() => { void verification.refetch(); }}>{t("identite.journalAcces.verification.verifier")}</button>
      {verification.isError && <AlerteErreur erreur={verification.error} />}
      <p role="status" className={classe(verification.data)}>{annonce()}</p>
    </section>
  );
}

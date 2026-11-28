import { useTranslation } from "react-i18next";
import { useSessionObservee } from "../../../commun/application/cas-utilisation/useSession";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { estSessionLocale } from "../../domaine/regle/sessionLocale";
import { useDemarrerEnrolement, useEtatSecondFacteur } from "../../application/cas-utilisation/useSecondFacteur";
import type { EtatSecondFacteur } from "../../domaine/modele/SecondFacteur";
import { EnrolementSecondFacteur } from "../composant/EnrolementSecondFacteur";

/** État courant : actif (codes de secours restants), ou l'activation proposée. */
function SectionEtat({ etat }: { readonly etat: EtatSecondFacteur }) {
  const { t } = useTranslation();
  const demarrage = useDemarrerEnrolement();
  if (demarrage.data !== undefined) return <EnrolementSecondFacteur enrolement={demarrage.data} />;
  if (etat.estActif) {
    return (
      <section aria-labelledby="titre-etat-second-facteur">
        <h2 id="titre-etat-second-facteur">{t("compte.secondFacteur.actif.titre")}</h2>
        <p>{t("compte.secondFacteur.actif.restants", { count: etat.codesSecoursRestants })}</p>
        <p>{t("compte.secondFacteur.actif.reinitialisation")}</p>
      </section>
    );
  }
  return (
    <section aria-labelledby="titre-etat-second-facteur">
      <h2 id="titre-etat-second-facteur">{t("compte.secondFacteur.inactif.titre")}</h2>
      <p>{t("compte.secondFacteur.inactif.explication")}</p>
      {demarrage.isError && <AlerteErreur erreur={demarrage.error} />}
      <button type="button" className="principal" disabled={demarrage.isPending} onClick={() => { demarrage.mutate(); }}>
        {t("compte.secondFacteur.inactif.activer")}
      </button>
    </section>
  );
}

/**
 * Second facteur du compte (VM-06, CA-10, UI) : enrôlement depuis une session ouverte seulement, jamais par le seul mot de passe
 * depuis Internet. Hors des plages internes de l'organisme, le code de l'application est ensuite demandé à chaque connexion. Une
 * session d'un fournisseur d'identité fédéré porte son propre second facteur (ADR 0036) : l'écran le dit, sans rien demander à l'API.
 */
export function PageSecondFacteur() {
  const { t } = useTranslation();
  const session = useSessionObservee();
  const etat = useEtatSecondFacteur();
  return (
    <main>
      <h1>{t("compte.secondFacteur.titre")}</h1>
      <p>{t("compte.secondFacteur.objet")}</p>
      {!estSessionLocale(session.jeton()) && <p role="status">{t("compte.secondFacteur.fournisseur")}</p>}
      {etat.isLoading && <p role="status">{t("commun.chargement")}</p>}
      {etat.isError && <AlerteErreur erreur={etat.error} />}
      {etat.data !== undefined && <SectionEtat etat={etat.data} />}
    </main>
  );
}

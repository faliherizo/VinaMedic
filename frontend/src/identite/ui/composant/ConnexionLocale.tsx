import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link, Navigate } from "react-router";
import { useSessionObservee } from "../../../commun/application/cas-utilisation/useSession";
import { retourApresConnexion } from "../../../commun/domaine/regle/cheminConnexion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useOuvrirSessionLocale } from "../../application/cas-utilisation/useConnexionLocale";
import { cheminAvecOrganisation, CHEMIN_MOT_DE_PASSE_OUBLIE } from "../../domaine/regle/cheminConnexionLocale";
import { ChampConnexion } from "./ChampConnexion";
import { useErreursDeChamp } from "./useErreursDeChamp";

interface Proprietes {
  /** Code de l'organisation du lien direct (`?organisation=`), proposé d'office. */
  readonly organisation: string | null;
  readonly retour: string;
}

/**
 * Connexion par compte local (VM-02, CA-1) : organisation, identifiant et mot de passe. Un refus reçoit un message unique, qui ne dit
 * jamais lequel des trois est en cause (CA-2) ; la session ouverte, retour à la page demandée, comme pour la démonstration.
 */
export function ConnexionLocale({ organisation, retour }: Proprietes) {
  const { t } = useTranslation();
  const session = useSessionObservee();
  const ouverture = useOuvrirSessionLocale();
  const { formulaire, messages } = useErreursDeChamp(ouverture.error);
  if (ouverture.isSuccess && session.estOuverte()) return <Navigate to={retourApresConnexion(retour)} replace />;
  const ouvrir = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    ouverture.mutate({ organisation: valeurDuChamp(formulaire, "organisation").trim(),
      identifiant: valeurDuChamp(formulaire, "identifiant").trim(), motDePasse: valeurDuChamp(formulaire, "motDePasse") });
  };
  return (
    <section aria-labelledby="titre-connexion-locale">
      <h2 id="titre-connexion-locale">{t("connexion.locale.titre")}</h2>
      <p>{t("connexion.locale.explication")}</p>
      <form ref={formulaire} onSubmit={ouvrir} noValidate>
        {ouverture.isError && <AlerteErreur erreur={ouverture.error} />}
        <ChampConnexion libelle={t("connexion.locale.organisation")} nom="organisation" autocomplete="off" valeurInitiale={organisation ?? ""}
          erreurs={messages("organisation")} />
        <ChampConnexion libelle={t("connexion.locale.identifiant")} nom="identifiant" autocomplete="username" erreurs={messages("identifiant")} />
        <ChampConnexion libelle={t("connexion.locale.motDePasse")} nom="motDePasse" autocomplete="current-password"
          erreurs={messages("motDePasse")} />
        <button type="submit" className="principal" disabled={ouverture.isPending}>{t("connexion.locale.bouton")}</button>
      </form>
      <p><Link to={cheminAvecOrganisation(CHEMIN_MOT_DE_PASSE_OUBLIE, organisation)}>{t("connexion.locale.oublie")}</Link></p>
    </section>
  );
}

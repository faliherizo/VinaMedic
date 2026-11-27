import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { UseMutationResult } from "@tanstack/react-query";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDefinirMotDePasse, usePolitiqueMotDePasse } from "../../application/cas-utilisation/useConnexionLocale";
import type { DefinitionMotDePasse } from "../../domaine/modele/ConnexionLocale";
import { cheminAvecOrganisation, CHEMIN_CONNEXION } from "../../domaine/regle/cheminConnexionLocale";
import { estConfirmationIdentique } from "../../domaine/regle/motDePasse";
import { ChampConnexion } from "./ChampConnexion";
import { ErreurNouveauMotDePasse } from "./ErreurNouveauMotDePasse";
import { ReglesMotDePasse } from "./ReglesMotDePasse";

const REGLES = "regles-mot-de-passe";
const DIFFERENTE = "confirmation-differente";

interface Proprietes {
  readonly organisation: string;
  readonly jeton: string;
}

interface ProprietesFormulaire extends Proprietes {
  readonly longueurMinimale: number;
  readonly definition: UseMutationResult<void, Error, DefinitionMotDePasse>;
}

/** Saisie et confirmation ; une confirmation différente est refusée avant tout envoi, le lien n'est donc pas consommé. */
function FormulaireMotDePasse({ organisation, jeton, longueurMinimale, definition }: ProprietesFormulaire) {
  const { t } = useTranslation();
  const [estDifferente, setEstDifferente] = useState(false);
  const definir = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    const motDePasse = valeurDuChamp(formulaire, "motDePasse");
    const estIdentique = estConfirmationIdentique(motDePasse, valeurDuChamp(formulaire, "confirmation"));
    setEstDifferente(!estIdentique);
    if (estIdentique) definition.mutate({ organisation, jeton, motDePasse });
  };
  const estNonConforme = definition.error instanceof ErreurApi && definition.error.erreurs.length > 0;
  return (
    <>
      <ReglesMotDePasse id={REGLES} longueurMinimale={longueurMinimale} />
      <form onSubmit={definir} noValidate>
        {estDifferente && <p role="alert" id={DIFFERENTE} className="erreur-champ">{t("connexion.reinitialisation.differente")}</p>}
        {!estDifferente && definition.error !== null
          && <ErreurNouveauMotDePasse erreur={definition.error} organisation={organisation} longueurMinimale={longueurMinimale} />}
        <ChampConnexion libelle={t("connexion.reinitialisation.motDePasse")} nom="motDePasse" autocomplete="new-password" decritPar={REGLES}
          estInvalide={estNonConforme} />
        <ChampConnexion libelle={t("connexion.reinitialisation.confirmation")} nom="confirmation" autocomplete="new-password"
          decritPar={estDifferente ? DIFFERENTE : undefined} estInvalide={estDifferente} />
        <button type="submit" className="principal" disabled={definition.isPending}>{t("connexion.reinitialisation.bouton")}</button>
      </form>
    </>
  );
}

/**
 * Définition d'un nouveau mot de passe par le lien reçu (VM-02, CA-4, CA-6) : règles annoncées avant la saisie, d'après la politique
 * de l'organisation ; une fois enregistré, la personne se connecte avec lui.
 */
export function NouveauMotDePasse({ organisation, jeton }: Proprietes) {
  const { t } = useTranslation();
  const politique = usePolitiqueMotDePasse(organisation);
  const definition = useDefinirMotDePasse();
  if (politique.isError) return <AlerteErreur erreur={politique.error} />;
  if (politique.data === undefined) return <p role="status">{t("commun.chargement")}</p>;
  return (
    <>
      {/* Région présente dès l'affichage : le succès ajouté ensuite est annoncé par les lecteurs d'écran (WCAG 4.1.3). */}
      <div role="status">{definition.isSuccess && <p className="avis">{t("connexion.reinitialisation.succes")}</p>}</div>
      {definition.isSuccess
        ? <p><Link to={cheminAvecOrganisation(CHEMIN_CONNEXION, organisation)}>{t("connexion.reinitialisation.seConnecter")}</Link></p>
        : <FormulaireMotDePasse organisation={organisation} jeton={jeton} longueurMinimale={politique.data.longueurMinimale} definition={definition} />}
    </>
  );
}

import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireAntimicrobien } from "../../application/cas-utilisation/useEcrireAntimicrobien";
import type { Antimicrobien, ChoixDose, DddSaisie, OptionCatalogue } from "../../domaine/modele/Antimicrobien";
import { ValeurDdd } from "../composant/ValeurDdd";

interface Proprietes {
  readonly antimicrobien: Antimicrobien;
  readonly choix: ChoixDose;
  readonly onFermer: () => void;
}

/** Saisie d'une DDD : voie et unité choisies dans les catalogues désignés, jamais en texte libre (ADR 0041). */
function FormulaireDdd({ antimicrobien, choix, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const definition = useEcrireAntimicrobien((gateway, ddd: DddSaisie) => gateway.definirDdd(antimicrobien.id, ddd));
  const options = (valeurs: readonly OptionCatalogue[]) => valeurs.map((valeur) => ({ valeur: valeur.code,
    libelle: libelleTraduit(valeur.libelles, i18n.language, valeur.code) }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    definition.mutate({ voie: valeurDuChamp(donnees, "voie"), quantite: valeurDuChamp(donnees, "quantite"),
      unite: valeurDuChamp(donnees, "unite"), effetDu: valeurDuChamp(donnees, "effetDu") }, { onSuccess: onFermer });
  };
  return (
    <>
      {definition.isError && <AlerteErreur erreur={definition.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("pharmacie.champ.voie")} nom="voie" options={options(choix.voies)} erreur={definition.error} />
        <ChampFormulaire libelle={t("pharmacie.champ.quantite")} nom="quantite" erreur={definition.error} />
        <ChampSelection libelle={t("pharmacie.champ.unite")} nom="unite" options={options(choix.unites)} erreur={definition.error} />
        <ChampFormulaire libelle={t("pharmacie.champ.effetDu")} aide={t("pharmacie.champ.aideEffetDu")} nom="effetDu" type="date"
          erreur={definition.error} />
        <button type="submit" disabled={definition.isPending}>{t("pharmacie.dddModale.ajouter")}</button>
      </form>
    </>
  );
}

/**
 * Historique des DDD et ajout d'une DDD datée (VM-01, CA-3 ; EF-19) : une révision n'efface jamais la valeur précédente. Sans
 * catalogues de voies et d'unités désignés, la saisie n'est pas proposée et l'écran dit quoi faire.
 */
export function ModaleDddAntimicrobien({ antimicrobien, choix, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const historique = antimicrobien.historiqueDdd;
  const estSaisissable = choix.voies.length > 0 && choix.unites.length > 0;
  return (
    <ModaleDialogue titre={t("pharmacie.dddModale.titre", { code: antimicrobien.code })} onFermer={onFermer}>
      <p>{t("pharmacie.dddModale.explication")}</p>
      <h3>{t("pharmacie.dddModale.historique")}</h3>
      {historique.length === 0 ? <p>{t("pharmacie.dddModale.aucune")}</p> : (
        <ul>{historique.map((ddd) => <li key={`${ddd.voie}-${ddd.effetDu}`}><ValeurDdd ddd={ddd} choix={choix} estDatee /></li>)}</ul>
      )}
      {estSaisissable ? <FormulaireDdd antimicrobien={antimicrobien} choix={choix} onFermer={onFermer} />
        : <p role="status">{t("pharmacie.dddModale.parametresIncomplets")}</p>}
    </ModaleDialogue>
  );
}

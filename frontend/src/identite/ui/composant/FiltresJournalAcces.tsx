import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { NATURES_ACCES, type CriteresJournalAcces } from "../../domaine/modele/JournalAcces";
import { criteresDepuisUrl } from "../../domaine/regle/criteresJournalAcces";

interface Proprietes {
  readonly criteres: CriteresJournalAcces;
  readonly erreur: unknown;
  readonly onFiltrer: (criteres: CriteresJournalAcces) => void;
}

/** Filtres du journal des accès (EF-34) : natures (OU), sujet exact, période de jours inclusifs ; appliqués à la demande. */
export function FiltresJournalAcces({ criteres, erreur, onFiltrer }: Proprietes) {
  const { t } = useTranslation();
  const filtrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const lus = criteresDepuisUrl(new URLSearchParams(donnees.getAll("nature").filter((nature) => typeof nature === "string")
      .map((nature) => ["nature", nature])));
    onFiltrer({ natures: lus.natures, sujet: valeurDuChamp(donnees, "sujet"), debut: valeurDuChamp(donnees, "debut"),
      fin: valeurDuChamp(donnees, "fin") });
  };
  return (
    <form onSubmit={filtrer} noValidate aria-label={t("identite.journalAcces.filtres")} className="filtres">
      <fieldset>
        <legend>{t("identite.journalAcces.natures")}</legend>
        {NATURES_ACCES.map((nature) => (
          <label className="case" key={nature}>
            <input type="checkbox" name="nature" value={nature} defaultChecked={criteres.natures.includes(nature)} />
            {t(`identite.journalAcces.nature.${nature}`)}
          </label>
        ))}
      </fieldset>
      <ChampFormulaire libelle={t("identite.journalAcces.sujet")} nom="sujet" erreur={erreur} aide={t("identite.journalAcces.sujetAide")}
        valeurInitiale={criteres.sujet} />
      <ChampFormulaire libelle={t("identite.journalAcces.debut")} nom="debut" type="date" erreur={erreur} valeurInitiale={criteres.debut} />
      <ChampFormulaire libelle={t("identite.journalAcces.fin")} nom="fin" type="date" erreur={erreur} valeurInitiale={criteres.fin} />
      <button type="submit">{t("identite.journalAcces.filtrer")}</button>
    </form>
  );
}

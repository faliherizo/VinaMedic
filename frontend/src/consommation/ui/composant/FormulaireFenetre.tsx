import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { FenetreInfection } from "../../domaine/modele/AntibiotiquesInfection";
import type { ErreurSaisie } from "../../domaine/modele/ErreurSaisie";
import { fenetreSaisie, JOURS_AVANT_PROPOSES, JOURS_MAXIMUM_FENETRE, JOURS_MINIMUM_FENETRE, JOURS_PENDANT_PROPOSES } from "../../domaine/regle/fenetre";
import { formaterJour } from "../../domaine/regle/formatage";
import { ChampSaisie } from "./ChampSaisie";

interface Proprietes {
  /** Dates de prélèvement proposées comme date de l'épisode (VM-05), la plus récente d'abord ; aucune sans `microbiologie.lire`. */
  readonly datesProposees: readonly string[];
  readonly onDemander: (fenetre: FenetreInfection) => void;
}

/** Raccourcis : chaque date de prélèvement de l'usager remplit la date de l'épisode (l'épisode reste un jugement clinique). */
function Raccourcis({ dates, onChoisir }: { readonly dates: readonly string[]; readonly onChoisir: (date: string) => void }) {
  const { t, i18n } = useTranslation();
  return (
    <div role="group" aria-labelledby="titre-raccourcis-episode">
      <p id="titre-raccourcis-episode">{t("consommation.infection.raccourcis")}</p>
      <div className="actions">
        {dates.map((date) => (
          <button key={date} type="button" onClick={() => { onChoisir(date); }}>
            {t("consommation.infection.utiliserDate", { date: formaterJour(date, i18n.language) })}
          </button>
        ))}
      </div>
    </div>
  );
}

/** Date de l'épisode et durées des fenêtres, validées avant tout appel ; chaque message dit quoi corriger. */
export function FormulaireFenetre({ datesProposees, onDemander }: Proprietes) {
  const { t } = useTranslation();
  const [episodeLe, setEpisodeLe] = useState("");
  const [erreurs, setErreurs] = useState<readonly ErreurSaisie[]>([]);
  const message = (champ: string) => {
    const erreur = erreurs.find((candidate) => candidate.champ === champ);
    return erreur === undefined ? undefined : t(`consommation.erreur.${erreur.code}`);
  };
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const resultat = fenetreSaisie({ episodeLe, joursAvant: valeurDuChamp(donnees, "joursAvant"),
      joursPendant: valeurDuChamp(donnees, "joursPendant") });
    setErreurs(resultat.erreurs);
    if (resultat.fenetre !== null) onDemander(resultat.fenetre);
  };
  const bornes = { min: JOURS_MINIMUM_FENETRE, max: JOURS_MAXIMUM_FENETRE, step: 1 };
  return (
    <form aria-label={t("consommation.infection.formulaire")} onSubmit={soumettre} noValidate>
      <ChampSaisie libelle={t("consommation.infection.episodeLe")} nom="episodeLe" type="date" required value={episodeLe}
        onChange={(evenement) => { setEpisodeLe(evenement.target.value); }} aide={t("consommation.infection.aideEpisode")}
        message={message("episodeLe")} />
      {datesProposees.length > 0 && <Raccourcis dates={datesProposees} onChoisir={setEpisodeLe} />}
      <ChampSaisie libelle={t("consommation.infection.joursAvant")} nom="joursAvant" type="number" {...bornes}
        defaultValue={JOURS_AVANT_PROPOSES} aide={t("consommation.infection.aideJours")} message={message("joursAvant")} />
      <ChampSaisie libelle={t("consommation.infection.joursPendant")} nom="joursPendant" type="number" {...bornes}
        defaultValue={JOURS_PENDANT_PROPOSES} aide={t("consommation.infection.aideJours")} message={message("joursPendant")} />
      <div className="actions">
        <button type="submit">{t("consommation.infection.afficher")}</button>
      </div>
    </form>
  );
}

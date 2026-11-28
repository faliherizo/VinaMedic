import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useAntibiotiquesInfection } from "../../application/cas-utilisation/useConsommation";
import type { FenetreInfection } from "../../domaine/modele/AntibiotiquesInfection";
import { FormulaireFenetre } from "./FormulaireFenetre";
import { TableauFenetre } from "./TableauFenetre";

/** États de la lecture : chargement, erreur annoncée, puis les deux fenêtres. */
function Fenetres({ patient, fenetre }: { readonly patient: string; readonly fenetre: FenetreInfection }) {
  const { t } = useTranslation();
  const antibiotiques = useAntibiotiquesInfection(patient, fenetre);
  if (antibiotiques.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (antibiotiques.isError) return <AlerteErreur erreur={antibiotiques.error} />;
  return (
    <>
      <TableauFenetre titre={t("consommation.infection.avant")} fenetre={antibiotiques.data.avant} />
      <TableauFenetre titre={t("consommation.infection.pendant")} fenetre={antibiotiques.data.pendant} />
    </>
  );
}

interface Proprietes {
  /** Dates de prélèvement des antibiogrammes de l'usager, composées par la fiche (un module n'en importe jamais un autre). */
  readonly datesProposees: readonly string[];
}

/**
 * Antibiotiques avant et pendant l'infection (VM-07, EF-26) : section de la fiche usager ; fenêtres modifiables autour de la date de
 * l'épisode choisie par l'utilisateur.
 */
export function SectionAntibiotiquesInfection({ datesProposees }: Proprietes) {
  const { t } = useTranslation();
  const patient = String(useParams()["id"]);
  const [fenetre, setFenetre] = useState<FenetreInfection | null>(null);
  return (
    <section aria-labelledby="titre-antibiotiques-infection">
      <h3 id="titre-antibiotiques-infection">{t("consommation.infection.titre")}</h3>
      <p>{t("consommation.infection.explication")}</p>
      <FormulaireFenetre datesProposees={datesProposees} onDemander={setFenetre} />
      {fenetre !== null && <Fenetres patient={patient} fenetre={fenetre} />}
    </section>
  );
}

import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useChirurgiesUsager } from "../../application/cas-utilisation/useProphylaxie";
import type { Chirurgie } from "../../domaine/modele/Prophylaxie";
import { ModaleAnnulationChirurgie } from "../modale/ModaleAnnulationChirurgie";
import { ModaleSaisieChirurgie } from "../modale/ModaleSaisieChirurgie";
import { TableauChirurgies } from "../composant/TableauChirurgies";

interface Proprietes {
  /** `decision.prophylaxie.saisir` : saisie et annulation proposées (le serveur refuse de toute façon). */
  readonly peutSaisir: boolean;
}

function ListeChirurgies({ patient, onAnnuler }: { readonly patient: string; readonly onAnnuler?: ((chirurgie: Chirurgie) => void) | undefined }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const chirurgies = useChirurgiesUsager(patient, page);
  if (chirurgies.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (chirurgies.isError) return <AlerteErreur erreur={chirurgies.error} />;
  if (chirurgies.data.elements.length === 0) return <p>{t("decision.prophylaxie.cas.aucun")}</p>;
  return (
    <>
      <TableauChirurgies chirurgies={chirurgies.data.elements} onAnnuler={onAnnuler} />
      <Pagination page={chirurgies.data.page} totalPages={chirurgies.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Antibioprophylaxie chirurgicale de l'usager (VM-11, EF-28) : cas saisis, saisie et annulation en modale ; section composée dans la fiche usager (vue de page, elle monte ses modales). */
export function PageChirurgiesUsager({ peutSaisir }: Proprietes) {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  const [saisie, setSaisie] = useState(false);
  const [annulee, setAnnulee] = useState<Chirurgie | null>(null);
  return (
    <section aria-labelledby="titre-chirurgies">
      <h3 id="titre-chirurgies">{t("decision.prophylaxie.section.titre")}</h3>
      {peutSaisir && <button type="button" onClick={() => setSaisie(true)}>{t("decision.prophylaxie.section.saisir")}</button>}
      <ListeChirurgies patient={id} onAnnuler={peutSaisir ? setAnnulee : undefined} />
      {saisie && <ModaleSaisieChirurgie patient={id} onFermer={() => setSaisie(false)} />}
      {annulee !== null && <ModaleAnnulationChirurgie chirurgie={annulee} onFermer={() => setAnnulee(null)} />}
    </section>
  );
}

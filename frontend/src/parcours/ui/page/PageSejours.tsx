import { useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useInstallationsParcours, useListeSejours } from "../../application/cas-utilisation/useSejours";
import type { CriteresSejours } from "../../domaine/modele/Parcours";
import { FormulaireSejours } from "../composant/FormulaireSejours";
import { TableauSejours } from "../composant/TableauSejours";

/** Refus de la recherche : chaque critère refusé est expliqué (période et durées sont des critères composés, WCAG 3.3.1). */
function ErreurRecherche({ erreur }: { readonly erreur: Error }) {
  const { t } = useTranslation();
  const champs = erreur instanceof ErreurApi ? erreur.erreurs : [];
  return (
    <>
      <AlerteErreur erreur={erreur} />
      {champs.length > 0 && <ul>{champs.map((champ) => <li key={champ.champ}>{t(`commun.erreur.${champ.code}`)}</li>)}</ul>}
    </>
  );
}

function Resultats({ criteres, onPage }: { readonly criteres: CriteresSejours; readonly onPage: (page: number) => void }) {
  const { t } = useTranslation();
  const sejours = useListeSejours(criteres);
  if (sejours.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (sejours.isError) return <ErreurRecherche erreur={sejours.error} />;
  if (sejours.data.elements.length === 0) return <p role="status">{t("parcours.liste.aucun")}</p>;
  return (
    <>
      <p role="status">{t("parcours.liste.trouves", { count: sejours.data.total })}</p>
      <TableauSejours sejours={sejours.data.elements} />
      <Pagination page={sejours.data.page} totalPages={sejours.data.totalPages} onChanger={onPage} />
    </>
  );
}

/** Séjours d'une installation (ST-16 a, ST-20, UI-62) : période d'admission, spécialité, médecin, durée, sexe, âge, tri ; pagination serveur. */
export function PageSejours() {
  const { t } = useTranslation();
  const installations = useInstallationsParcours();
  const [criteres, setCriteres] = useState<CriteresSejours | null>(null);
  return (
    <main>
      <h1>{t("parcours.liste.titre")}</h1>
      <p>{t("parcours.liste.explication")}</p>
      {installations.isError && <AlerteErreur erreur={installations.error} />}
      <FormulaireSejours installations={installations.data ?? []} onRechercher={setCriteres} />
      {criteres !== null && criteres.installationId === "" && <p role="alert">{t("parcours.liste.installationRequise")}</p>}
      {criteres !== null && criteres.installationId !== "" && (
        <Resultats criteres={criteres} onPage={(page) => { setCriteres({ ...criteres, page }); }} />
      )}
    </main>
  );
}

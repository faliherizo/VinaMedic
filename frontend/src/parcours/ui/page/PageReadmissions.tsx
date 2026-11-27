import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useInstallationsParcours, useReadmissions } from "../../application/cas-utilisation/useSejours";
import type { CriteresReadmissions, InstallationParcours } from "../../domaine/modele/Parcours";
import { TableauReadmissions } from "../composant/TableauReadmissions";

/** Refus du calcul : chaque critère refusé est expliqué (WCAG 3.3.1). */
function ErreurCalcul({ erreur }: { readonly erreur: Error }) {
  const { t } = useTranslation();
  const champs = erreur instanceof ErreurApi ? erreur.erreurs : [];
  return (
    <>
      <AlerteErreur erreur={erreur} />
      {champs.length > 0 && <ul>{champs.map((champ) => <li key={champ.champ}>{t(`commun.erreur.${champ.code}`)}</li>)}</ul>}
    </>
  );
}

function Resultat({ criteres, installations, onPage }: { readonly criteres: CriteresReadmissions;
  readonly installations: readonly InstallationParcours[]; readonly onPage: (page: number) => void }) {
  const { t, i18n } = useTranslation();
  const resultat = useReadmissions(criteres);
  if (resultat.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (resultat.isError) return <ErreurCalcul erreur={resultat.error} />;
  const { sejoursIndex, readmissions, taux, delaiJours } = resultat.data;
  const pourcentage = taux === null ? t("parcours.readmissions.sansSortie")
    : t("parcours.readmissions.taux", { taux: new Intl.NumberFormat(i18n.language, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(taux) });
  return (
    <section aria-labelledby="titre-resultat-readmissions">
      <h2 id="titre-resultat-readmissions">{t("parcours.readmissions.resultat")}</h2>
      <p role="status">{pourcentage}</p>
      <p>{t("parcours.readmissions.comptes", { readmissions, sejoursIndex, delaiJours })}</p>
      {resultat.data.elements.length > 0 && (
        <>
          <TableauReadmissions readmissions={resultat.data.elements} installations={installations} />
          <Pagination page={resultat.data.page} totalPages={resultat.data.totalPages} onChanger={onPage} />
        </>
      )}
    </section>
  );
}

/** Taux de réadmission (ST-18, A.4.11, UI-68) : installation, période de sortie, délai (30 jours par défaut) ; détail paginé par le serveur. */
export function PageReadmissions() {
  const { t } = useTranslation();
  const installations = useInstallationsParcours();
  const [criteres, setCriteres] = useState<CriteresReadmissions | null>(null);
  const liste = installations.data ?? [];
  const calculer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    setCriteres({ installationId: valeurDuChamp(donnees, "installationId"), debut: valeurDuChamp(donnees, "debut"), fin: valeurDuChamp(donnees, "fin"),
      delaiJours: valeurDuChamp(donnees, "delaiJours"), page: 1 });
  };
  return (
    <main>
      <h1>{t("parcours.readmissions.titre")}</h1>
      <p>{t("parcours.readmissions.explication")}</p>
      {installations.isError && <AlerteErreur erreur={installations.error} />}
      <form onSubmit={calculer} noValidate aria-label={t("parcours.readmissions.criteres")}>
        <ChampSelection libelle={t("parcours.liste.installation")} nom="installationId" optionVide={t("parcours.liste.choisir")}
          options={liste.map((installation) => ({ valeur: installation.id, libelle: `${installation.code} — ${installation.nom}` }))}
          erreur={undefined} />
        <ChampFormulaire libelle={t("parcours.readmissions.debut")} nom="debut" type="date" erreur={undefined} />
        <ChampFormulaire libelle={t("parcours.readmissions.fin")} nom="fin" type="date" erreur={undefined} />
        <ChampFormulaire libelle={t("parcours.readmissions.delai")} nom="delaiJours" type="number" valeurInitiale="30" erreur={undefined}
          aide={t("parcours.readmissions.aideDelai")} />
        <button type="submit">{t("parcours.readmissions.calculer")}</button>
      </form>
      {criteres !== null && criteres.installationId === "" && <p role="alert">{t("parcours.liste.installationRequise")}</p>}
      {criteres !== null && criteres.installationId !== "" && (
        <Resultat criteres={criteres} installations={liste} onPage={(page) => { setCriteres({ ...criteres, page }); }} />
      )}
    </main>
  );
}

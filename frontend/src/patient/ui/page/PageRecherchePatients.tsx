import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useRecherchePatients } from "../../application/cas-utilisation/useRecherchePatients";
import type { CriteresRecherche } from "../../domaine/modele/Patient";
import { LONGUEUR_MINIMALE_NOM } from "../../domaine/regle/estRechercheValide";
import { RechercheParIdentifiant } from "../composant/RechercheParIdentifiant";
import { TableauPatients } from "../composant/TableauPatients";

function criteresDe(parametres: URLSearchParams): CriteresRecherche {
  return { nom: parametres.get("nom") ?? "", dateNaissance: parametres.get("naissance") ?? "", page: Number(parametres.get("page") ?? "1") };
}

function texte(valeur: FormDataEntryValue | null): string {
  return typeof valeur === "string" ? valeur : "";
}

/**
 * Recherche de patients (UI-31) : critères nominatifs et page dans l'URL (normes §5), résultats paginés côté serveur ; la recherche par
 * identifiant (EF-025) garde sa valeur hors de l'URL.
 */
export function PageRecherchePatients() {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const criteres = criteresDe(parametres);
  const resultats = useRecherchePatients(criteres);
  const champNom = useId();
  const champNaissance = useId();
  const nomTropCourt = criteres.nom.trim().length > 0 && criteres.nom.trim().length < LONGUEUR_MINIMALE_NOM;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    setParametres({ nom: texte(donnees.get("nom")), naissance: texte(donnees.get("naissance")), page: "1" });
  };
  const changerPage = (page: number) => setParametres({ nom: criteres.nom, naissance: criteres.dateNaissance, page: String(page) });
  return (
    <main>
      <h1>{t("patient.recherche.titre")}</h1>
      <form role="search" onSubmit={soumettre}>
        <label htmlFor={champNom}>{t("patient.recherche.nom")}</label>
        <input id={champNom} name="nom" defaultValue={criteres.nom} aria-describedby={nomTropCourt ? `${champNom}-erreur` : undefined} />
        {nomTropCourt && <p id={`${champNom}-erreur`}>{t("patient.recherche.nomTropCourt")}</p>}
        <label htmlFor={champNaissance}>{t("patient.recherche.dateNaissance")}</label>
        <input id={champNaissance} name="naissance" type="date" defaultValue={criteres.dateNaissance} />
        <button type="submit">{t("patient.recherche.lancer")}</button>
      </form>
      {resultats.isError && <AlerteErreur erreur={resultats.error} />}
      {resultats.data?.elements.length === 0 && <p>{t("patient.recherche.aucun")}</p>}
      {resultats.data !== undefined && resultats.data.elements.length > 0 && (
        <>
          <TableauPatients patients={resultats.data.elements} />
          <Pagination page={resultats.data.page} totalPages={resultats.data.totalPages} onChanger={changerPage} />
        </>
      )}
      <RechercheParIdentifiant />
    </main>
  );
}

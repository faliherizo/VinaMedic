import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { GroupeCases, type OptionCase, valeursCochees } from "../../../commun/ui/composant/GroupeCases";
import { useValeursFiltresListe } from "../../application/cas-utilisation/useListesTravail";
import type { CriteresListe } from "../../domaine/modele/ListesTravail";

interface Proprietes {
  readonly liste: string;
  readonly criteres: CriteresListe;
  /** Refus de l'API sur la liste (400 nommant le filtre) : affiché sous le groupe qu'il désigne. */
  readonly erreur: unknown;
  readonly onCriteres: (criteres: CriteresListe) => void;
}

/** Valeurs proposées, plus celles qu'une adresse partagée a choisies et que la liste ne porte plus (pour pouvoir les décocher). */
function avecChoisies(options: readonly OptionCase[], choisies: readonly string[]): readonly OptionCase[] {
  const connues = new Set(options.map((option) => option.valeur));
  return [...options, ...choisies.filter((code) => !connues.has(code)).map((code) => ({ valeur: code, libelle: code }))];
}

function useMessage(erreur: unknown) {
  const { t } = useTranslation();
  return (champ: string): string | undefined => {
    const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(champ) : undefined;
    return code === undefined ? undefined : t(`commun.erreur.${code}`);
  };
}

/**
 * Filtres combinés des usagers de la liste (EF-17, VM-26) : en alerte seulement ; médecins, motifs d'admission et spécialités à
 * valeurs multiples, proposés parmi ceux que portent ses usagers ; appliqués à la demande, effacés d'un geste, tri conservé.
 */
export function FiltresUsagers({ liste, criteres, erreur, onCriteres }: Proprietes) {
  const { t, i18n } = useTranslation();
  const valeurs = useValeursFiltresListe(liste);
  const message = useMessage(erreur);
  const code = (valeur: { readonly code: string; readonly libelles: Readonly<Record<string, string>> }) =>
    ({ valeur: valeur.code, libelle: libelleTraduit(valeur.libelles, i18n.language, valeur.code) });
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    onCriteres({ ...criteres, enAlerte: formulaire.get("enAlerte") !== null, medecins: valeursCochees(formulaire, "medecin"),
      motifs: valeursCochees(formulaire, "motif"), specialites: valeursCochees(formulaire, "specialite") });
  };
  return (
    <form onSubmit={appliquer} aria-label={t("listesTravail.filtres.titre")} className="filtres">
      {valeurs.isError && <AlerteErreur erreur={valeurs.error} />}
      <label className="case"><input type="checkbox" name="enAlerte" defaultChecked={criteres.enAlerte} />{t("listesTravail.enAlerte")}</label>
      <GroupeCases legende={t("listesTravail.filtres.medecin")} nom="medecin" choisies={criteres.medecins} message={message("medecin")}
        options={avecChoisies((valeurs.data?.medecins ?? []).map((medecin) => ({ valeur: medecin.code,
          libelle: t("listesTravail.filtres.medecinCode", { nom: medecin.nom, code: medecin.code }) })), criteres.medecins)} />
      <GroupeCases legende={t("listesTravail.filtres.motif")} nom="motif" choisies={criteres.motifs} message={message("motif")}
        options={avecChoisies((valeurs.data?.motifs ?? []).map(code), criteres.motifs)} />
      <GroupeCases legende={t("listesTravail.filtres.specialite")} nom="specialite" choisies={criteres.specialites}
        message={message("specialite")} options={avecChoisies((valeurs.data?.specialites ?? []).map(code), criteres.specialites)} />
      <div className="actions">
        <button type="submit">{t("listesTravail.filtres.appliquer")}</button>
        <button type="button" onClick={() => { onCriteres({ ...criteres, enAlerte: false, medecins: [], motifs: [], specialites: [] }); }}>
          {t("listesTravail.filtres.effacer")}</button>
      </div>
    </form>
  );
}

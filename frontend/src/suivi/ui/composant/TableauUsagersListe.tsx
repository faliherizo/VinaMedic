import { useId } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { ChampTriListe, CodeTraduit, CriteresListe, UniteProposee, UsagerListe } from "../../domaine/modele/ListesTravail";
import { sensAnnonce } from "../../domaine/regle/listesTravail";

/** Tabulation : la région défilante reçoit le focus pour défiler au clavier (WCAG 2.1.1). */
const REGION_DEFILANTE_FOCALISABLE = 0;

export type ActionUsager = "annoter" | "retirer";

interface Proprietes {
  readonly usagers: readonly UsagerListe[];
  readonly criteres: CriteresListe;
  readonly unites: readonly UniteProposee[];
  readonly onTrier: (champ: ChampTriListe) => void;
  readonly onAction: (usager: UsagerListe, action: ActionUsager) => void;
}

/** Identifiant court de l'usager (identifiant interne, jamais un NAM ni un no de dossier) : la fiche fait le reste. */
export function identifiantCourt(patientId: string): string {
  return patientId.slice(0, 8);
}

function useFormats() {
  const { i18n } = useTranslation();
  const date = (instant: string) => new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium" }).format(new Date(instant));
  const code = (valeur: CodeTraduit | null) => valeur === null ? null : libelleTraduit(valeur.libelles, i18n.language, valeur.code);
  return { date, code };
}

/** Colonne de chaque champ de tri. */
const COLONNE_DU_TRI: Readonly<Record<ChampTriListe, string>> = { PRIORITE: "alertes", AGE: "age", SEXE: "sexe",
  SPECIALITE: "service", MOTIF: "motif", DUREE: "duree" };

/** En-tête triable : le bouton dit ce qu'il fait, l'en-tête trié l'annonce par `aria-sort` (la flèche vient de la feuille de style). */
function EnTete({ champ, criteres, onTrier }: { readonly champ: ChampTriListe; readonly criteres: CriteresListe;
  readonly onTrier: (champ: ChampTriListe) => void }) {
  const { t } = useTranslation();
  const sens = sensAnnonce(criteres, champ);
  return (
    <th scope="col" aria-sort={sens ?? "none"}>
      <button type="button" className="bouton-tri" onClick={() => { onTrier(champ); }}>
        {t(`listesTravail.colonnes.${COLONNE_DU_TRI[champ]}`)}
        <span className="visuellement-masque">{t(sens === "ascending" ? "listesTravail.tri.inverser" : "listesTravail.tri.trier")}</span>
      </button>
    </th>
  );
}

function Lieu({ usager, unites }: { readonly usager: UsagerListe; readonly unites: readonly UniteProposee[] }) {
  const { t } = useTranslation();
  const { date } = useFormats();
  const sejour = usager.sejour;
  if (sejour === null) return <>{t("listesTravail.sansSejour")}</>;
  if (sejour.sortiLe !== null) return <>{t("listesTravail.sortiLe", { date: date(sejour.sortiLe) })}</>;
  const unite = unites.find((candidate) => candidate.id === sejour.uniteId);
  const nom = unite === undefined ? t("listesTravail.uniteInconnue") : t("listesTravail.unite", { unite: unite.nom,
    installation: unite.installationNom });
  return <>{nom}{sejour.dansLUniteDepuis !== null && <><br />{t("listesTravail.depuis", { date: date(sejour.dansLUniteDepuis) })}</>}</>;
}

/** Alertes lisibles sans la couleur (WCAG 1.4.1) : nombre, rang de la priorité la plus haute et « nouvelle » écrits. */
function Alertes({ usager }: { readonly usager: UsagerListe }) {
  const { t } = useTranslation();
  const alertes = usager.alertes;
  if (alertes.ouvertes === 0) return <>{t("listesTravail.alertes.aucune")}</>;
  return (
    <>
      {t("listesTravail.alertes.ouvertes", { count: alertes.ouvertes })}
      {alertes.prioriteRang !== null && <><br />{t("listesTravail.alertes.priorite", { rang: alertes.prioriteRang,
        code: alertes.prioriteCode ?? "" })}</>}
      {alertes.nouvellesDuJour > 0 && <><br /><strong className="etiquette-nouvelle">
        {t("listesTravail.alertes.nouvelles", { count: alertes.nouvellesDuJour })}</strong></>}
    </>
  );
}

function CellulesSejour({ usager }: { readonly usager: UsagerListe }) {
  const { t } = useTranslation();
  const { code } = useFormats();
  const rien = t("listesTravail.rien");
  const sejour = usager.sejour;
  if (sejour === null) return <><td>{rien}</td><td>{rien}</td><td>{rien}</td><td>{rien}</td><td>{rien}</td><td>{rien}</td></>;
  return (
    <>
      <td>{t("listesTravail.duree", { count: sejour.dureeJours })}</td>
      <td>{code(sejour.specialite) ?? rien}</td>
      <td>{sejour.medecin?.nom ?? rien}</td>
      <td>{code(sejour.motif) ?? rien}</td>
      <td>{sejour.sexe ?? rien}</td>
      <td>{sejour.age === null ? rien : t("listesTravail.age", { count: sejour.age })}</td>
    </>
  );
}

function CelluleSuivi({ usager }: { readonly usager: UsagerListe }) {
  const { t } = useTranslation();
  const { date } = useFormats();
  if (usager.suivi === null) return <td>{t("listesTravail.sansSuivi")}</td>;
  return <td>{t("listesTravail.suiviPar", { responsable: usager.suivi.responsable, date: date(usager.suivi.depuis) })}</td>;
}

function Ligne({ usager, unites, onAction }: Omit<Proprietes, "usagers" | "criteres" | "onTrier"> & { readonly usager: UsagerListe }) {
  const { t } = useTranslation();
  const nom = identifiantCourt(usager.patientId);
  return (
    <tr>
      <th scope="row"><Link to={`/patients/${encodeURIComponent(usager.patientId)}`}>{t("listesTravail.ouvrirFiche", { usager: nom })}</Link>
        {usager.origine === "AJOUTE" && <><br />{t("listesTravail.ajoute")}</>}</th>
      <td><Lieu usager={usager} unites={unites} /></td>
      <CellulesSejour usager={usager} />
      <td><Alertes usager={usager} /></td>
      <td>{usager.entree?.annotation ?? t("listesTravail.rien")}</td>
      <CelluleSuivi usager={usager} />
      <td>
        <div className="actions">
          <button type="button" onClick={() => { onAction(usager, "annoter"); }}>{t("listesTravail.annoter", { usager: nom })}</button>
          <button type="button" onClick={() => { onAction(usager, "retirer"); }}>{t("listesTravail.retirer", { usager: nom })}</button>
        </div>
      </td>
    </tr>
  );
}

/**
 * Usagers d'une liste de travail (EF-09, EF-17) : localisation et parcours depuis l'ADT, alertes, annotation, responsable du suivi ;
 * tri par en-têtes (serveur), défilement horizontal contenu dans sa région focalisable (aucun défilement de page à 390 px).
 */
export function TableauUsagersListe({ usagers, criteres, unites, onTrier, onAction }: Proprietes) {
  const { t } = useTranslation();
  const titre = useId();
  const tri = { criteres, onTrier };
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="tableau-liste-travail">
        <caption id={titre}>{t("listesTravail.tableau")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("listesTravail.colonnes.usager")}</th><th scope="col">{t("listesTravail.colonnes.lieu")}</th>
            <EnTete champ="DUREE" {...tri} /><EnTete champ="SPECIALITE" {...tri} />
            <th scope="col">{t("listesTravail.colonnes.medecin")}</th>
            <EnTete champ="MOTIF" {...tri} /><EnTete champ="SEXE" {...tri} /><EnTete champ="AGE" {...tri} /><EnTete champ="PRIORITE" {...tri} />
            <th scope="col">{t("listesTravail.colonnes.annotation")}</th><th scope="col">{t("listesTravail.colonnes.suivi")}</th>
            <th scope="col">{t("listesTravail.colonnes.actions")}</th>
          </tr>
        </thead>
        <tbody>
          {usagers.map((usager) => <Ligne key={usager.patientId} usager={usager} unites={unites} onAction={onAction} />)}
        </tbody>
      </table>
    </div>
  );
}

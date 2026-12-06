import { render, type RenderResult } from "@testing-library/react";
import type { FournisseurIdentite } from "../identite/application/port/FournisseurIdentite";
import { FournisseurIdentiteMemoire } from "./FournisseurIdentiteMemoire";
import type { ReactElement } from "react";
import { I18nextProvider } from "react-i18next";
import { createMemoryRouter, RouterProvider } from "react-router";
import { Application } from "../app/demarrage/Application";
import { routes } from "../app/routes/routes";
import type { Session } from "../commun/application/port/Session";
import type { ConnexionGateway } from "../identite/application/port/ConnexionGateway";
import { ConnexionMemoire } from "./ConnexionMemoire";
import type { ConnexionLocaleGateway } from "../identite/application/port/ConnexionLocaleGateway";
import { ConnexionLocaleMemoire } from "./ConnexionLocaleMemoire";
import type { ConnexionAnnuaireGateway } from "../identite/application/port/ConnexionAnnuaireGateway";
import type { SecondFacteurGateway } from "../identite/application/port/SecondFacteurGateway";
import type { AnnuaireGateway } from "../identite/application/port/AnnuaireGateway";
import type { JournalAccesGateway } from "../identite/application/port/JournalAccesGateway";
import { ConnexionAnnuaireMemoire } from "./ConnexionAnnuaireMemoire";
import { SecondFacteurMemoire } from "./SecondFacteurMemoire";
import { AnnuaireMemoire } from "./AnnuaireMemoire";
import { JournalAccesMemoire } from "./JournalAccesMemoire";
import { SessionFactice } from "./SessionFactice";
import { creerI18n } from "../commun/i18n/configuration/creerI18n";
import type { OrganisationGateway } from "../organisation/application/port/OrganisationGateway";
import { OrganisationMemoire } from "./OrganisationMemoire";
import type { PatientGateway } from "../patient/application/port/PatientGateway";
import type { AccesGateway } from "../identite/application/port/AccesGateway";
import { AccesMemoire } from "./AccesMemoire";
import type { IntegrationGateway } from "../integration/application/port/IntegrationGateway";
import { IntegrationMemoire } from "./IntegrationMemoire";
import type { LaboratoireGateway } from "../laboratoire/application/port/LaboratoireGateway";
import { LaboratoireMemoire } from "./LaboratoireMemoire";
import type { PharmacieGateway } from "../pharmacie/application/port/PharmacieGateway";
import { PharmacieMemoire } from "./PharmacieMemoire";
import type { MicrobiologieGateway } from "../microbiologie/application/port/MicrobiologieGateway";
import { MicrobiologieMemoire } from "./MicrobiologieMemoire";
import type { ConsommationGateway } from "../consommation/application/port/ConsommationGateway";
import { ConsommationMemoire } from "./ConsommationMemoire";
import type { SuiviGateway } from "../suivi/application/port/SuiviGateway";
import { SuiviMemoire } from "./SuiviMemoire";
import type { ListesTravailGateway } from "../suivi/application/port/ListesTravailGateway";
import { ListesTravailMemoire } from "./ListesTravailMemoire";
import type { DecisionGateway } from "../decision/application/port/DecisionGateway";
import { DecisionMemoire } from "./DecisionMemoire";
import type { InterventionGateway } from "../intervention/application/port/InterventionGateway";
import { InterventionMemoire } from "./InterventionMemoire";
import type { NotesGateway } from "../intervention/application/port/NotesGateway";
import { NotesMemoire } from "./NotesMemoire";
import type { RapportGateway } from "../rapport/application/port/RapportGateway";
import { RapportMemoire } from "./RapportMemoire";
import type { ParcoursGateway } from "../parcours/application/port/ParcoursGateway";
import { ParcoursMemoire } from "./ParcoursMemoire";
import type { ConfigurationGateway } from "../configuration/application/port/ConfigurationGateway";
import { ConfigurationMemoire } from "./ConfigurationMemoire";
import type { IncidentGateway } from "../incident/application/port/IncidentGateway";
import { IncidentMemoire } from "./IncidentMemoire";
import type { PlateformeGateway } from "../locataire/application/port/PlateformeGateway";
import { PlateformeMemoire } from "./PlateformeMemoire";
import type { PortabiliteGateway } from "../portabilite/application/port/PortabiliteGateway";
import { PortabiliteMemoire } from "./PortabiliteMemoire";
import type { RetentionGateway } from "../retention/application/port/RetentionGateway";
import { RetentionMemoire } from "./RetentionMemoire";
import type { NotificationGateway } from "../notification/application/port/NotificationGateway";
import { NotificationMemoire } from "./NotificationMemoire";
import type { AuditGateway } from "../audit/application/port/AuditGateway";
import { AuditMemoire } from "./AuditMemoire";
import type { CataloguesGateway } from "../referentiel/application/port/CataloguesGateway";
import type { TypesIdentifiantGateway } from "../referentiel/application/port/TypesIdentifiantGateway";
import { CataloguesMemoire } from "./CataloguesMemoire";
import { PatientMemoire } from "./PatientMemoire";
import { TypesIdentifiantMemoire } from "./TypesIdentifiantMemoire";

/** Session ouverte d'un utilisateur du tenant « tenant-a » (une instance par rendu : une déconnexion ne fuit pas d'un test à l'autre). */
export function sessionLocataire(): SessionFactice {
  return new SessionFactice({ jeton: "jeton-test", locataire: "tenant-a", portee: "locataire", permissionsPlateforme: [] });
}

/** Session d'un opérateur de la plateforme (ADR 0011), dotée de toutes les permissions de la console. */
export function sessionPlateforme(): SessionFactice {
  return new SessionFactice({ jeton: "jeton-plateforme", locataire: "", portee: "plateforme",
    permissionsPlateforme: ["plateforme.locataires.lire", "plateforme.locataires.administrer", "plateforme.locataires.detruire",
      "plateforme.offres.lire", "plateforme.offres.administrer", "plateforme.facturation.lire", "plateforme.facturation.administrer"] });
}

interface Options {
  readonly session?: Session;
  readonly connexion?: ConnexionGateway;
  readonly connexionLocale?: ConnexionLocaleGateway;
  readonly connexionAnnuaire?: ConnexionAnnuaireGateway;
  readonly secondFacteur?: SecondFacteurGateway;
  readonly annuaire?: AnnuaireGateway;
  readonly journalAcces?: JournalAccesGateway;
  readonly fournisseurIdentite?: FournisseurIdentite;
  readonly patients?: PatientGateway;
  readonly typesIdentifiant?: TypesIdentifiantGateway;
  readonly organisation?: OrganisationGateway;
  readonly catalogues?: CataloguesGateway;
  readonly acces?: AccesGateway;
  readonly integration?: IntegrationGateway;
  readonly laboratoire?: LaboratoireGateway;
  readonly pharmacie?: PharmacieGateway;
  readonly parcours?: ParcoursGateway;
  readonly microbiologie?: MicrobiologieGateway;
  readonly consommation?: ConsommationGateway;
  readonly suivi?: SuiviGateway;
  readonly listesTravail?: ListesTravailGateway;
  readonly decision?: DecisionGateway;
  readonly intervention?: InterventionGateway;
  readonly notes?: NotesGateway;
  readonly rapport?: RapportGateway;
  readonly audit?: AuditGateway;
  readonly configuration?: ConfigurationGateway;
  readonly notification?: NotificationGateway;
  readonly retention?: RetentionGateway;
  readonly portabilite?: PortabiliteGateway;
  readonly plateforme?: PlateformeGateway;
  readonly incident?: IncidentGateway;
  readonly langue?: string;
}

/** Doublures en mémoire par défaut, remplacées une à une par les options d'un test. */
function defauts() {
  return {
    session: sessionLocataire(), connexion: new ConnexionMemoire(), connexionLocale: new ConnexionLocaleMemoire(),
    connexionAnnuaire: new ConnexionAnnuaireMemoire(), secondFacteur: new SecondFacteurMemoire(), annuaire: new AnnuaireMemoire(), journalAcces: new JournalAccesMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire(), patients: new PatientMemoire([]), typesIdentifiant: new TypesIdentifiantMemoire([]),
    organisation: new OrganisationMemoire(), catalogues: new CataloguesMemoire(), acces: new AccesMemoire(),
    integration: new IntegrationMemoire(), laboratoire: new LaboratoireMemoire(), pharmacie: new PharmacieMemoire(), parcours: new ParcoursMemoire(),
    microbiologie: new MicrobiologieMemoire(),
    consommation: new ConsommationMemoire(),
    suivi: new SuiviMemoire(),
    listesTravail: new ListesTravailMemoire(),
    decision: new DecisionMemoire(),
    intervention: new InterventionMemoire(),
    notes: new NotesMemoire(),
    rapport: new RapportMemoire(),
    audit: new AuditMemoire(),
    configuration: new ConfigurationMemoire(),
    notification: new NotificationMemoire(),
    retention: new RetentionMemoire(),
    portabilite: new PortabiliteMemoire(),
    plateforme: new PlateformeMemoire(),
    incident: new IncidentMemoire(),
  };
}

/** Rend l'application complète sur une route, avec des doublures en mémoire à la place des adaptateurs HTTP. */
export function rendreRoute(chemin: string, options: Options = {}): RenderResult & { readonly routeur: ReturnType<typeof createMemoryRouter> } {
  const { langue, ...surcharges } = options;
  const dependances = { ...defauts(), ...surcharges };
  const routeur = createMemoryRouter(routes, { initialEntries: [chemin] });
  const rendu = render(
    <Application dependances={dependances} i18n={creerI18n(langue)}>
      <RouterProvider router={routeur} />
    </Application>,
  );
  return { ...rendu, routeur };
}

/** Rend un composant isolé avec les traductions (fr-CA). */
export function rendreAvecTraductions(element: ReactElement): RenderResult {
  const i18n = creerI18n();
  const rendu = render(<I18nextProvider i18n={i18n}>{element}</I18nextProvider>);
  return { ...rendu, rerender: (suivant) => { rendu.rerender(<I18nextProvider i18n={i18n}>{suivant}</I18nextProvider>); } };
}

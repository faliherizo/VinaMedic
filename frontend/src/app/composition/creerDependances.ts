import { sha256 } from "../../commun/domaine/regle/sha256";
import type { IncidentGateway } from "../../incident/application/port/IncidentGateway";
import { IncidentGatewayHttp } from "../../incident/infrastructure/http/IncidentGatewayHttp";
import type { PlateformeGateway } from "../../locataire/application/port/PlateformeGateway";
import { PlateformeGatewayHttp } from "../../locataire/infrastructure/http/PlateformeGatewayHttp";
import type { PortabiliteGateway } from "../../portabilite/application/port/PortabiliteGateway";
import { PortabiliteGatewayHttp } from "../../portabilite/infrastructure/http/PortabiliteGatewayHttp";
import type { RetentionGateway } from "../../retention/application/port/RetentionGateway";
import { RetentionGatewayHttp } from "../../retention/infrastructure/http/RetentionGatewayHttp";
import type { NotificationGateway } from "../../notification/application/port/NotificationGateway";
import { NotificationGatewayHttp } from "../../notification/infrastructure/http/NotificationGatewayHttp";
import type { ConfigurationGateway } from "../../configuration/application/port/ConfigurationGateway";
import { ConfigurationGatewayHttp } from "../../configuration/infrastructure/http/ConfigurationGatewayHttp";
import type { AuditGateway } from "../../audit/application/port/AuditGateway";
import { AuditGatewayHttp } from "../../audit/infrastructure/http/AuditGatewayHttp";
import type { Session } from "../../commun/application/port/Session";
import { ClientHttpFetch } from "../../commun/infrastructure/http/ClientHttpFetch";
import type { AccesGateway } from "../../identite/application/port/AccesGateway";
import type { ConnexionGateway } from "../../identite/application/port/ConnexionGateway";
import { ConnexionGatewayHttp } from "../../identite/infrastructure/http/ConnexionGatewayHttp";
import type { ConnexionLocaleGateway } from "../../identite/application/port/ConnexionLocaleGateway";
import { ConnexionLocaleGatewayHttp } from "../../identite/infrastructure/http/ConnexionLocaleGatewayHttp";
import type { ConnexionAnnuaireGateway } from "../../identite/application/port/ConnexionAnnuaireGateway";
import { ConnexionAnnuaireGatewayHttp } from "../../identite/infrastructure/http/ConnexionAnnuaireGatewayHttp";
import type { SecondFacteurGateway } from "../../identite/application/port/SecondFacteurGateway";
import { SecondFacteurGatewayHttp } from "../../identite/infrastructure/http/SecondFacteurGatewayHttp";
import type { AnnuaireGateway } from "../../identite/application/port/AnnuaireGateway";
import { AnnuaireGatewayHttp } from "../../identite/infrastructure/http/AnnuaireGatewayHttp";
import type { JournalAccesGateway } from "../../identite/application/port/JournalAccesGateway";
import { JournalAccesGatewayHttp } from "../../identite/infrastructure/http/JournalAccesGatewayHttp";
import type { FournisseurIdentite } from "../../identite/application/port/FournisseurIdentite";
import { FournisseurIdentiteHttp } from "../../identite/infrastructure/http/FournisseurIdentiteHttp";
import { AccesGatewayHttp } from "../../identite/infrastructure/http/AccesGatewayHttp";
import type { IntegrationGateway } from "../../integration/application/port/IntegrationGateway";
import { IntegrationGatewayHttp } from "../../integration/infrastructure/http/IntegrationGatewayHttp";
import type { LaboratoireGateway } from "../../laboratoire/application/port/LaboratoireGateway";
import { LaboratoireGatewayHttp } from "../../laboratoire/infrastructure/http/LaboratoireGatewayHttp";
import type { PharmacieGateway } from "../../pharmacie/application/port/PharmacieGateway";
import { PharmacieGatewayHttp } from "../../pharmacie/infrastructure/http/PharmacieGatewayHttp";
import type { MicrobiologieGateway } from "../../microbiologie/application/port/MicrobiologieGateway";
import { MicrobiologieGatewayHttp } from "../../microbiologie/infrastructure/http/MicrobiologieGatewayHttp";
import type { ConsommationGateway } from "../../consommation/application/port/ConsommationGateway";
import { ConsommationGatewayHttp } from "../../consommation/infrastructure/http/ConsommationGatewayHttp";
import type { SuiviGateway } from "../../suivi/application/port/SuiviGateway";
import { SuiviGatewayHttp } from "../../suivi/infrastructure/http/SuiviGatewayHttp";
import type { ListesTravailGateway } from "../../suivi/application/port/ListesTravailGateway";
import { ListesTravailGatewayHttp } from "../../suivi/infrastructure/http/ListesTravailGatewayHttp";
import type { DecisionGateway } from "../../decision/application/port/DecisionGateway";
import { DecisionGatewayHttp } from "../../decision/infrastructure/http/DecisionGatewayHttp";
import type { InterventionGateway } from "../../intervention/application/port/InterventionGateway";
import { InterventionGatewayHttp } from "../../intervention/infrastructure/http/InterventionGatewayHttp";
import type { NotesGateway } from "../../intervention/application/port/NotesGateway";
import type { RapportGateway } from "../../rapport/application/port/RapportGateway";
import { RapportGatewayHttp } from "../../rapport/infrastructure/http/RapportGatewayHttp";
import { NotesGatewayHttp } from "../../intervention/infrastructure/http/NotesGatewayHttp";
import type { ParcoursGateway } from "../../parcours/application/port/ParcoursGateway";
import { ParcoursGatewayHttp } from "../../parcours/infrastructure/http/ParcoursGatewayHttp";
import type { OrganisationGateway } from "../../organisation/application/port/OrganisationGateway";
import { OrganisationGatewayHttp } from "../../organisation/infrastructure/http/OrganisationGatewayHttp";
import type { PatientGateway } from "../../patient/application/port/PatientGateway";
import { PatientGatewayHttp } from "../../patient/infrastructure/http/PatientGatewayHttp";
import type { CataloguesGateway } from "../../referentiel/application/port/CataloguesGateway";
import type { TypesIdentifiantGateway } from "../../referentiel/application/port/TypesIdentifiantGateway";
import { CataloguesGatewayHttp } from "../../referentiel/infrastructure/http/CataloguesGatewayHttp";
import { TypesIdentifiantGatewayHttp } from "../../referentiel/infrastructure/http/TypesIdentifiantGatewayHttp";

/** Ports dont dépend l'interface ; seule la racine de composition choisit leurs adaptateurs (normes §2, D). */
export interface Dependances {
  readonly session: Session;
  readonly connexion: ConnexionGateway;
  /** Connexion par compte local (VM-02, ADR 0039). */
  readonly connexionLocale: ConnexionLocaleGateway;
  /** Connexion par l'annuaire LDAPS de l'organisme (VM-06, ADR 0045). */
  readonly connexionAnnuaire: ConnexionAnnuaireGateway;
  /** Second facteur TOTP : vérification du défi et enrôlement (VM-06). */
  readonly secondFacteur: SecondFacteurGateway;
  /** Administration de l'annuaire, des groupes et des plages internes (VM-06). */
  readonly annuaire: AnnuaireGateway;
  /** Journal des accès chaîné par empreintes (EF-34, VM-21). */
  readonly journalAcces: JournalAccesGateway;
  /** Fournisseur d'identité de l'organisation (ST-14, ADR 0026). */
  readonly fournisseurIdentite: FournisseurIdentite;
  readonly patients: PatientGateway;
  readonly typesIdentifiant: TypesIdentifiantGateway;
  readonly organisation: OrganisationGateway;
  readonly catalogues: CataloguesGateway;
  readonly acces: AccesGateway;
  readonly integration: IntegrationGateway;
  readonly laboratoire: LaboratoireGateway;
  /** Référentiel des antimicrobiens (VM-01). */
  readonly pharmacie: PharmacieGateway;
  readonly parcours: ParcoursGateway;
  /** Antibiogrammes reçus (VM-05). */
  readonly microbiologie: MicrobiologieGateway;
  /** Consommation des antimicrobiens (VM-07). */
  readonly consommation: ConsommationGateway;
  readonly suivi: SuiviGateway;
  readonly listesTravail: ListesTravailGateway;
  /** Règles de dépistage et alertes (VM-10). */
  readonly decision: DecisionGateway;
  /** Interventions et leur suivi (VM-12). */
  readonly intervention: InterventionGateway;
  /** Notes évolutives, leurs modèles, signature et PDF (VM-13). */
  readonly notes: NotesGateway;
  /** Rapports préconfigurés et ad hoc, exports (VM-15). */
  readonly rapport: RapportGateway;
  readonly audit: AuditGateway;
  readonly configuration: ConfigurationGateway;
  readonly notification: NotificationGateway;
  readonly retention: RetentionGateway;
  readonly portabilite: PortabiliteGateway;
  readonly plateforme: PlateformeGateway;
  readonly incident: IncidentGateway;
}

export function creerDependances(session: Session, langue: () => string, transport: typeof fetch = fetch): Dependances {
  const http = new ClientHttpFetch(session, langue, transport);
  return {
    session,
    patients: new PatientGatewayHttp(http),
    typesIdentifiant: new TypesIdentifiantGatewayHttp(http),
    organisation: new OrganisationGatewayHttp(http),
    catalogues: new CataloguesGatewayHttp(http),
    acces: new AccesGatewayHttp(http),
    connexion: new ConnexionGatewayHttp(http),
    connexionLocale: new ConnexionLocaleGatewayHttp(http),
    connexionAnnuaire: new ConnexionAnnuaireGatewayHttp(http),
    secondFacteur: new SecondFacteurGatewayHttp(http),
    annuaire: new AnnuaireGatewayHttp(http),
    journalAcces: new JournalAccesGatewayHttp(http),
    fournisseurIdentite: fournisseurIdentite(),
    integration: new IntegrationGatewayHttp(http),
    laboratoire: new LaboratoireGatewayHttp(http),
    pharmacie: new PharmacieGatewayHttp(http),
    parcours: new ParcoursGatewayHttp(http),
    microbiologie: new MicrobiologieGatewayHttp(http),
    consommation: new ConsommationGatewayHttp(http),
    suivi: new SuiviGatewayHttp(http),
    listesTravail: new ListesTravailGatewayHttp(http),
    decision: new DecisionGatewayHttp(http),
    intervention: new InterventionGatewayHttp(http),
    notes: new NotesGatewayHttp(http),
    rapport: new RapportGatewayHttp(http),
    audit: new AuditGatewayHttp(http),
    configuration: new ConfigurationGatewayHttp(http),
    notification: new NotificationGatewayHttp(http),
    retention: new RetentionGatewayHttp(http),
    portabilite: new PortabiliteGatewayHttp(http),
    plateforme: new PlateformeGatewayHttp(http),
    incident: new IncidentGatewayHttp(http),
  };
}

/** Royaume et client du fournisseur d'identité (ST-14), servis sous /oidc par la même origine ; valeurs de construction du client. */
function fournisseurIdentite(): FournisseurIdentite {
  const royaume: unknown = import.meta.env["VITE_OIDC_ROYAUME"];
  const client: unknown = import.meta.env["VITE_OIDC_CLIENT"];
  return new FournisseurIdentiteHttp(window.location.origin, typeof royaume === "string" ? royaume : "vinamedic-demo",
    typeof client === "string" ? client : "vinamedic-web", { stockage: sessionStorage, transport: (adresse, options) => fetch(adresse, options),
      crypto: { aleatoire: (octets) => crypto.getRandomValues(new Uint8Array(octets)),
        sha256: (texte) => Promise.resolve(sha256(texte)) } });
}

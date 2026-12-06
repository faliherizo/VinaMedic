/** Lieu de l'usager reçu avec une alerte ou une intervention (VM-27) ; l'unité est omise si aucun mouvement effectif ne la désigne. */
export interface LieuUsagerDto {
  readonly installationId: string;
  readonly installationCode: string;
  readonly uniteId?: string;
  readonly uniteNom?: string;
}

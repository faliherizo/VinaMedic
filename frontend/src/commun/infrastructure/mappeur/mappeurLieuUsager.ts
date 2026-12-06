import type { LieuUsager } from "../../domaine/modele/LieuUsager";
import type { LieuUsagerDto } from "../dto/LieuUsagerDto";

/** Lieu reçu → modèle : absent (usager sans séjour en cours ou hors de la portée de l'utilisateur) devient `null`. */
export function versLieuUsager(dto: LieuUsagerDto | null | undefined): LieuUsager | null {
  if (dto == null) return null;
  return { installationCode: dto.installationCode, uniteNom: dto.uniteNom ?? null };
}

package ca.vinaitsolution.vinamedic.pharmacie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;

import java.util.Optional;

/** Antimicrobiens du tenant ; un antimicrobien d'un autre tenant n'existe pas. */
public interface AntimicrobienRepository {

    /** @throws ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise si le code est pris */
    void ajouter(Antimicrobien antimicrobien);

    /** Remplace description, DDD et périodes de surveillance par celles de l'agrégat. */
    void mettreAJour(Antimicrobien antimicrobien);

    Optional<Antimicrobien> parId(LocataireId locataire, AntimicrobienId id);

    Optional<Antimicrobien> parCode(LocataireId locataire, CodeAntimicrobien code);
}

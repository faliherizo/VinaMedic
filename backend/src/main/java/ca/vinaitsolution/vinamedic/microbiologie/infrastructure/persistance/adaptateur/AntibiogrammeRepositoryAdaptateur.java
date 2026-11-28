package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot.AntibiogrammeDepot;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot.SensibiliteDepot;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot.VersionAntibiogrammeDepot;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.AntibiogrammeJpa;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.SensibiliteJpa;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.VersionAntibiogrammeJpa;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur.MicrobiologiePersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant, en ajout seul (ADR 0043) : chaque ligne est insérée une fois
 * ({@code persist}), aucune n'est mise à jour ni supprimée. Une clé déjà prise (même isolat, même numéro de version, ajoutés par un
 * message concurrent) devient {@link ReceptionConcurrente}.
 */
@Repository
public class AntibiogrammeRepositoryAdaptateur implements AntibiogrammeRepository {

    private final AntibiogrammeDepot antibiogrammes;
    private final VersionAntibiogrammeDepot versions;
    private final SensibiliteDepot sensibilites;
    private final PorteeLocataire portee;

    @PersistenceContext
    private EntityManager entites;

    public AntibiogrammeRepositoryAdaptateur(AntibiogrammeDepot antibiogrammes, VersionAntibiogrammeDepot versions,
                                             SensibiliteDepot sensibilites, PorteeLocataire portee) {
        this.antibiogrammes = antibiogrammes;
        this.versions = versions;
        this.sensibilites = sensibilites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Antibiogramme> parIsolat(LocataireId locataire, ResultatRef resultat, NumeroIsolat isolat) {
        portee.appliquer(locataire);
        return antibiogrammes.findByLocataireIdAndResultatIdAndNumeroIsolat(locataire.valeur(), resultat.valeur(), isolat.valeur())
                .map(entete -> MicrobiologiePersistanceMappeur.antibiogramme(entete,
                        versions.findByLocataireIdAndAntibiogrammeIdOrderByNumeroAsc(locataire.valeur(), entete.id()),
                        sensibilites.findByLocataireIdAndAntibiogrammeIdOrderByNumeroVersionAscRangAsc(locataire.valeur(),
                                entete.id())));
    }

    @Override
    @Transactional
    public void ajouter(Antibiogramme antibiogramme) {
        portee.appliquer(antibiogramme.locataire());
        ecrire(() -> {
            entites.persist(new AntibiogrammeJpa(antibiogramme));
            antibiogramme.versions().forEach(version -> persister(antibiogramme, version));
        });
    }

    @Override
    @Transactional
    public void ajouterVersion(Antibiogramme antibiogramme) {
        portee.appliquer(antibiogramme.locataire());
        ecrire(() -> persister(antibiogramme, antibiogramme.courante()));
    }

    private void persister(Antibiogramme antibiogramme, VersionAntibiogramme version) {
        UUID locataire = antibiogramme.locataire().valeur();
        UUID id = antibiogramme.id().valeur();
        entites.persist(new VersionAntibiogrammeJpa(locataire, id, version));
        IntStream.range(0, version.constats().sensibilites().size()).forEach(rang -> entites.persist(new SensibiliteJpa(
                new SensibiliteJpa.Position(locataire, id, version.numero(), rang), version.constats().sensibilites().get(rang))));
    }

    private void ecrire(Runnable insertions) {
        try {
            insertions.run();
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, ReceptionConcurrente::new);
        }
    }
}

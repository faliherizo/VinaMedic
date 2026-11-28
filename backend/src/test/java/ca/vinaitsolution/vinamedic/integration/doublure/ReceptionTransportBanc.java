package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RapprochementPatientGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ReceptionTransportGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementAdtGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementOruGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Banc de la réception par transport (ST-15) : la réception réelle de ST-01 sur doublures en mémoire, tenants actifs ou non, module
 * {@code integration} actif ou non par tenant ; horloge et identifiant d'accusé fixes.
 */
public final class ReceptionTransportBanc {

    public static final Instant MAINTENANT = Instant.parse("2026-11-20T15:04:05Z");
    public static final UUID IDENTIFIANT_ACCUSE = UUID.fromString("0f3c2b1a-1111-4000-8000-0000000000aa");

    private final IntegrationMemoire memoire = new IntegrationMemoire();
    private final PortsVoisinsFixes voisins = new PortsVoisinsFixes();
    private final Set<LocataireId> inactifs = new HashSet<>();
    private final Set<LocataireId> sansIntegration = new HashSet<>();
    private final ReceptionTransportGestionnaire reception;

    public ReceptionTransportBanc() {
        RapprochementPatientGestionnaire rapprochement = new RapprochementPatientGestionnaire(voisins);
        RecevoirMessageGestionnaire recevoir = new RecevoirMessageGestionnaire(memoire,
                new JournalMessagesGestionnaire(memoire, memoire,
                    new JournalMessagesGestionnaire.Outils(UUID::randomUUID, horloge(), evenement -> { })),
                new TraitementMessageGestionnaire(new TraitementAdtGestionnaire(voisins, rapprochement, voisins),
                        new TraitementOruGestionnaire(rapprochement, voisins, voisins, voisins),
                        new TraitementPharmacieGestionnaire(rapprochement, voisins, voisins)), unite());
        reception = new ReceptionTransportGestionnaire(recevoir, new ReceptionTransportGestionnaire.Controles(registre(),
                locataire -> sansIntegration.contains(locataire) ? Set.of(ReceptionTransportGestionnaire.MODULE) : Set.of()),
                new ReceptionTransportGestionnaire.Outils(horloge(), () -> IDENTIFIANT_ACCUSE));
    }

    public ReceptionTransportGestionnaire reception() {
        return reception;
    }

    public PortsVoisinsFixes voisins() {
        return voisins;
    }

    /** Connecteur actif de ce code dans ce tenant, sur une installation qui a l'unité URG. */
    public Connecteur connecteur(LocataireId locataire, String code) {
        UUID installation = UUID.randomUUID();
        voisins.unite(installation, "URG");
        Connecteur connecteur = IntegrationFabrique.connecteur(locataire, code, installation);
        memoire.ajouter(connecteur);
        return connecteur;
    }

    public void desactiver(Connecteur connecteur) {
        connecteur.desactiver();
        memoire.mettreAJour(connecteur);
    }

    public void suspendre(LocataireId locataire) {
        inactifs.add(locataire);
    }

    public void retirerIntegration(LocataireId locataire) {
        sansIntegration.add(locataire);
    }

    /** Messages journalisés de ce tenant (ST-01 : aucun pour un message rejeté). */
    public List<MessageEntrant> messages(LocataireId locataire) {
        return memoire.messages().stream().filter(message -> message.locataire().equals(locataire)).toList();
    }

    private RegistreLocataires registre() {
        return new RegistreLocataires() {
            @Override
            public boolean estActif(LocataireId locataire) {
                return !inactifs.contains(locataire);
            }

            @Override
            public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
                return false;
            }
        };
    }

    public static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-20");
            }
        };
    }

    private static UniteDeTravail unite() {
        return new UniteDeTravail() {
            @Override
            public <T> T executer(Supplier<T> traitement) {
                return traitement.get();
            }
        };
    }
}

package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.infrastructure.DonneesCliniquesEssai;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import ca.vinaitsolution.vinamedic.support.Jetons;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Étantdonné;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépistage des opportunités d'intervention (VM-10 : EF-10, EF-11, EF-23, EF-24, EF-29). Jeu : {@code depistage.json}. L'échelle
 * de priorité, les molécules et leurs périodes de surveillance, l'usager et ses administrations sont posés en base, comme les
 * poseraient le référentiel (VM-01) et la réception RAS (VM-04, fonctionnalité 16), qui publie aussi, dans sa transaction,
 * l'événement {@code AdministrationEnregistree} inscrivant l'usager à la boîte du dépistage ; les règles, leur approbation, les alertes et
 * leurs actions passent par l'API ; le passage du dépistage est l'étape « le dépistage s'exécute » (boîte du seul tenant).
 */
public class EtapesDepistage {

    private final Monde monde;
    private final ApplicationEventPublisher publicateur;
    private final TransactionTemplate transaction;
    private final Map<String, DonneesCliniquesEssai.Molecule> molecules = new HashMap<>();

    public EtapesDepistage(Monde monde, ApplicationContext contexte) {
        this.monde = monde;
        this.publicateur = contexte;
        this.transaction = new TransactionTemplate(contexte.getBean(PlatformTransactionManager.class));
    }

    private DonneesCliniquesEssai donnees() {
        return new DonneesCliniquesEssai(monde.locataire());
    }

    private static LocalDate aujourdhui() {
        return DonneesCliniquesEssai.AUJOURDHUI;
    }

    @Étantdonné("l'échelle de priorité de l'organisme et un usager hospitalisé")
    public void lEchelleEtUnUsager() {
        Jetons.inscrire(monde.locataire());
        donnees().echelle();
        UUID usager = donnees().patient();
        monde.retenir("usager", usager.toString());
    }

    @Et("la molécule {texte} de classe ATC {texte}, sous surveillance depuis {int} jours")
    public void uneMoleculeSurveillee(String code, String codeAtc, int jours) {
        molecules.put(code, donnees().antimicrobien(code, codeAtc, aujourdhui().minusDays(jours), null));
    }

    @Et("la molécule {texte} de classe ATC {texte}, retirée de la surveillance aujourd'hui")
    public void uneMoleculeRetiree(String code, String codeAtc) {
        molecules.put(code, donnees().antimicrobien(code, codeAtc, aujourdhui().minusDays(60), aujourdhui()));
    }

    @Et("{texte} administrée à l'usager chaque jour depuis {int} jours")
    public void administreeDepuis(String code, int jours) {
        UUID usager = UUID.fromString(monde.identifiant("usager"));
        donnees().administrations(usager, molecules.get(code), aujourdhui().minusDays(jours - 1L), aujourdhui());
        transaction.executeWithoutResult(etat -> publicateur.publishEvent(new AdministrationEnregistree(new LocataireId(monde.locataire()),
                UUID.randomUUID(), usager, Optional.empty(), code, "IV", aujourdhui(), "AJOUT")));
    }
}

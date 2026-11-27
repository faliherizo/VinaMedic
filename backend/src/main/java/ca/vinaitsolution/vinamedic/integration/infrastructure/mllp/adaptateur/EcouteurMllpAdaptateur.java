package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.port.EtatEcouteurs;
import ca.vinaitsolution.vinamedic.integration.application.vue.EcouteurVue;
import ca.vinaitsolution.vinamedic.integration.infrastructure.mllp.DependancesMllp;
import ca.vinaitsolution.vinamedic.integration.infrastructure.mllp.EcouteMllp;
import ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes.ProprietesMllp;
import org.springframework.context.SmartLifecycle;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Écouteurs MLLP de l'installation (ST-15, ADR 0030) : ouverts au démarrage de l'application (un fil virtuel d'acceptation par écouteur),
 * arrêtés avant la fermeture de la base ; état exposé, filtré sur le tenant, à l'écran Intégration. Sans écouteur déclaré : rien n'est
 * ouvert.
 */
public class EcouteurMllpAdaptateur implements SmartLifecycle, EtatEcouteurs {

    private final ProprietesMllp proprietes;
    private final DependancesMllp dependances;
    private final List<EcouteMllp> ecoutes = new CopyOnWriteArrayList<>();

    public EcouteurMllpAdaptateur(ProprietesMllp proprietes, DependancesMllp dependances) {
        this.proprietes = proprietes;
        this.dependances = dependances;
    }

    @Override
    public void start() {
        proprietes.ecouteurs().forEach(ecouteur -> {
            EcouteMllp ecoute = EcouteMllp.ouvrir(proprietes, ecouteur, dependances);
            ecoutes.add(ecoute);
            Thread.ofVirtual().name("mllp-ecoute-" + ecouteur.connecteur()).start(ecoute::accepter);
        });
    }

    @Override
    public void stop() {
        ecoutes.parallelStream().forEach(EcouteMllp::arreter);
        ecoutes.clear();
    }

    @Override
    public boolean isRunning() {
        return !ecoutes.isEmpty();
    }

    @Override
    public List<EcouteurVue> ecouteurs(LocataireId locataire) {
        return ecoutes.stream().filter(ecoute -> ecoute.estDu(locataire)).map(EcouteMllp::vue).toList();
    }
}

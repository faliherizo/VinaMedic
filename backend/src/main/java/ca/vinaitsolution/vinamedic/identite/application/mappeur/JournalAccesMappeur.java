package ca.vinaitsolution.vinamedic.identite.application.mappeur;

import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.MaillonJournalAcces;

/** Entrée relue → maillon de la chaîne, pour sa vérification (EF-34, VM-21). */
public final class JournalAccesMappeur {

    private JournalAccesMappeur() {
    }

    /** Seule une entrée chaînée devient un maillon ; la lecture de la chaîne n'en rend pas d'autre. */
    public static MaillonJournalAcces maillon(EntreeJournalAccesVue vue) {
        EntreeJournalAccesVue.Chainage chainage = vue.chainage().orElseThrow();
        EntreeJournalAccesVue.Contenu contenu = vue.contenu();
        return new MaillonJournalAcces(chainage.rang(), vue.horodatage(), new MaillonJournalAcces.Contenu(contenu.nature(), contenu.sujet(),
                contenu.methode(), contenu.origine(), contenu.detail()), chainage.precedente(), chainage.empreinte());
    }
}

package ca.vinaitsolution.vinamedic.portabilite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.portabilite.application.commande.ExporterTenantCommande;
import ca.vinaitsolution.vinamedic.portabilite.application.vue.ExportAutoriseVue;
import ca.vinaitsolution.vinamedic.portabilite.domaine.entite.DemandeExport;
import ca.vinaitsolution.vinamedic.portabilite.domaine.port.RegistreExportsRepository;
import ca.vinaitsolution.vinamedic.portabilite.domaine.valeur.ExportId;
import ca.vinaitsolution.vinamedic.portabilite.domaine.valeur.MotifExport;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Autorise un export complet (MT-09 a, règle 4) : motif valide, demande consignée avant tout envoi. */
public class ExporterTenantGestionnaire {

    static final String MOTIF_INVALIDE = "portabilite.motif-invalide";
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private final RegistreExportsRepository registre;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public ExporterTenantGestionnaire(RegistreExportsRepository registre, GenerateurIdentifiant generateur, Horloge horloge) {
        this.registre = registre;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    public ExportAutoriseVue traiter(ExporterTenantCommande commande) {
        String motif = Objects.requireNonNullElse(commande.motif(), "");
        if (!MotifExport.estValide(motif)) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_INVALIDE);
        }
        Instant maintenant = horloge.maintenant();
        DemandeExport demande = new DemandeExport(new ExportId(generateur.nouveau()), commande.locataire(), commande.acteur(),
                new MotifExport(motif), maintenant);
        registre.consigner(demande);
        return new ExportAutoriseVue(demande.id().valeur().toString(), "export-vinamedic-" + HORODATAGE.format(maintenant) + ".zip");
    }
}

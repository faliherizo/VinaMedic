#!/usr/bin/env python3
"""
Génère les modèles BPMN 2.0 des processus P1 à P6 de VinaMedic, avec leur diagramme (BPMN DI) : chaque fichier s'ouvre dans
Camunda Modeler ou bpmn.io, couloirs et formes placés.

    python3 scripts/generer_bpmn.py

Sortie : docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/bpmn/P<n>_<nom>.bpmn

Un processus se décrit par ses couloirs, ses nœuds (dans l'ordre de lecture) et ses flux. La mise en page est calculée :
colonne = rang du nœud, rangée = couloir. Modifier la description ici, puis régénérer — jamais le XML à la main.
"""
from pathlib import Path
from xml.sax.saxutils import escape

SORTIE = Path(__file__).resolve().parent.parent / "docs" / "SQCN-SRI-2026-5126-01_Dossier_Analyse" / "03_architecture" / "bpmn"
NS = ('xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL" xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI" '
      'xmlns:dc="http://www.omg.org/spec/DD/20100524/DC" xmlns:di="http://www.omg.org/spec/DD/20100524/DI" '
      'xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"')
TAILLE = {"startEvent": (36, 36), "endEvent": (36, 36), "intermediateCatchEvent": (36, 36), "exclusiveGateway": (50, 50),
          "parallelGateway": (50, 50), "userTask": (120, 80), "serviceTask": (120, 80), "sendTask": (120, 80),
          "receiveTask": (120, 80), "task": (120, 80)}
COLONNE, HAUTEUR_COULOIR, MARGE_X, ENTETE = 170, 160, 90, 30

# (id, type, nom, couloir) ; flux : (source, cible, nom ou "")
PROCESSUS = [
    ("P1_integration_message", "P1 — Intégration d'un message clinique", ["Système source", "VinaMedic — intégration", "Administrateur de l'organisme"], [
        ("debut", "startEvent", "Message HL7 émis", 0),
        ("envoyer", "sendTask", "Transmettre (MLLP/TLS)", 0),
        ("recevoir", "receiveTask", "Recevoir et horodater", 1),
        ("doublon", "exclusiveGateway", "MSH-10 déjà reçu ?", 1),
        ("ack_doublon", "sendTask", "ACK AA (doublon ignoré)", 1),
        ("resoudre", "serviceTask", "Analyser, résoudre les codes source", 1),
        ("connu", "exclusiveGateway", "Codes et usager résolus ?", 1),
        ("quarantaine", "serviceTask", "Mettre en quarantaine, ACK AE", 1),
        ("corriger", "userTask", "Corriger la correspondance, rejouer", 2),
        ("enregistrer", "serviceTask", "Enregistrer dans le module cible, publier l'événement", 1),
        ("fin", "endEvent", "Donnée intégrée", 1),
        ("fin_doublon", "endEvent", "Rien à faire", 1),
    ], [("debut", "envoyer", ""), ("envoyer", "recevoir", ""), ("recevoir", "doublon", ""), ("doublon", "ack_doublon", "oui"),
        ("ack_doublon", "fin_doublon", ""), ("doublon", "resoudre", "non"), ("resoudre", "connu", ""), ("connu", "enregistrer", "oui"),
        ("connu", "quarantaine", "non"), ("quarantaine", "corriger", ""), ("corriger", "resoudre", "rejeu"), ("enregistrer", "fin", "")]),
    ("P2_depistage_alerte", "P2 — Dépistage et alerte", ["VinaMedic — décision", "Superutilisateur"], [
        ("debut", "startEvent", "Donnée intégrée ou passage quotidien", 0),
        ("contexte", "serviceTask", "Construire le contexte de l'usager", 0),
        ("regles", "serviceTask", "Évaluer les règles en vigueur (version)", 0),
        ("constat", "exclusiveGateway", "Constat ?", 0),
        ("existe", "exclusiveGateway", "Alerte ouverte ou reportée ?", 0),
        ("creer", "serviceTask", "Créer l'alerte (priorité du catalogue), marquer nouvelle", 0),
        ("rearmer", "serviceTask", "Mettre à jour sans doublon", 0),
        ("fin", "endEvent", "Alerte en liste de travail", 0),
        ("fin_rien", "endEvent", "Aucune alerte", 0),
        ("ajuster", "userTask", "Ajuster seuils et règles (nouvelle version datée)", 1),
    ], [("debut", "contexte", ""), ("contexte", "regles", ""), ("regles", "constat", ""), ("constat", "fin_rien", "non"),
        ("constat", "existe", "oui"), ("existe", "creer", "non"), ("existe", "rearmer", "oui"), ("creer", "fin", ""), ("rearmer", "fin", ""),
        ("ajuster", "regles", "s'applique à la date d'effet")]),
    ("P3_revue_intervention", "P3 — Revue d'alerte et intervention", ["Pharmacien d'antibiogouvernance", "Prescripteur", "VinaMedic"], [
        ("debut", "startEvent", "Alerte en liste de travail", 0),
        ("revoir", "userTask", "Revoir la ligne du temps et l'alerte", 0),
        ("pertinente", "exclusiveGateway", "Intervention requise ?", 0),
        ("reporter", "userTask", "Reporter à une date ou classer non pertinente", 0),
        ("recommander", "userTask", "Formuler la recommandation", 0),
        ("decider", "userTask", "Accepter ou refuser", 1),
        ("consigner", "serviceTask", "Consigner l'intervention et son résultat", 2),
        ("suivi", "exclusiveGateway", "Suivi requis ?", 2),
        ("planifier", "serviceTask", "Planifier le suivi (liste de travail)", 2),
        ("fin", "endEvent", "Alerte close", 2),
        ("fin_report", "endEvent", "Alerte reportée", 0),
    ], [("debut", "revoir", ""), ("revoir", "pertinente", ""), ("pertinente", "reporter", "non"), ("reporter", "fin_report", ""),
        ("pertinente", "recommander", "oui"), ("recommander", "decider", ""), ("decider", "consigner", ""), ("consigner", "suivi", ""),
        ("suivi", "planifier", "oui"), ("suivi", "fin", "non"), ("planifier", "fin", "")]),
    ("P4_note_signature", "P4 — Note évolutive et signature", ["Pharmacien", "VinaMedic — intervention", "Dossier de l'usager"], [
        ("debut", "startEvent", "Intervention consignée", 0),
        ("generer", "serviceTask", "Générer la note du modèle (identifiants, codes à barres)", 1),
        ("rediger", "userTask", "Relire et modifier", 0),
        ("signer", "userTask", "Signer (ré-authentification)", 0),
        ("sceller", "serviceTask", "Sceller : empreinte, identité, instant, version", 1),
        ("pdf", "serviceTask", "Produire le PDF/A", 1),
        ("deposer", "sendTask", "Déposer au dossier (D-01)", 1),
        ("recevoir", "receiveTask", "Recevoir la note", 2),
        ("fin", "endEvent", "Note au dossier", 2),
    ], [("debut", "generer", ""), ("generer", "rediger", ""), ("rediger", "signer", ""), ("signer", "sceller", ""), ("sceller", "pdf", ""),
        ("pdf", "deposer", ""), ("deposer", "recevoir", ""), ("recevoir", "fin", "")]),
    ("P5_indicateurs_rapports", "P5 — Indicateurs et rapports", ["Utilisateur", "VinaMedic — rapport"], [
        ("debut", "startEvent", "Demande ou calendrier", 0),
        ("choisir", "userTask", "Choisir un modèle ou composer ad hoc (filtres multiples)", 0),
        ("calculer", "serviceTask", "Calculer DDD / DOT / LOT, antibiogramme, corrélations", 1),
        ("rendre", "serviceTask", "Rendre tableau et graphique", 1),
        ("exporter", "exclusiveGateway", "Exporter ?", 1),
        ("fichier", "serviceTask", "Produire PDF, XLSX ou CSV", 1),
        ("consulter", "userTask", "Consulter, filtrer, trier", 0),
        ("fin", "endEvent", "Rapport livré", 0),
    ], [("debut", "choisir", ""), ("choisir", "calculer", ""), ("calculer", "rendre", ""), ("rendre", "exporter", ""),
        ("exporter", "fichier", "oui"), ("exporter", "consulter", "non"), ("fichier", "consulter", ""), ("consulter", "fin", "")]),
    ("P6_configuration_referentiels", "P6 — Configuration de la terminologie et des règles", ["Superutilisateur", "Second approbateur", "VinaMedic — référentiel"], [
        ("debut", "startEvent", "Besoin de changement", 0),
        ("saisir", "userTask", "Saisir la nouvelle valeur ou version, date d'effet", 0),
        ("valider", "serviceTask", "Valider (schéma, chevauchement de périodes)", 2),
        ("approuver", "userTask", "Approuver (autre personne)", 1),
        ("approuve", "exclusiveGateway", "Approuvée ?", 1),
        ("publier", "serviceTask", "Publier, journaliser (chaîne d'empreintes)", 2),
        ("fin", "endEvent", "En vigueur à la date d'effet", 2),
        ("fin_refus", "endEvent", "Refusée (motif)", 1),
    ], [("debut", "saisir", ""), ("saisir", "valider", ""), ("valider", "approuver", ""), ("approuver", "approuve", ""),
        ("approuve", "publier", "oui"), ("approuve", "fin_refus", "non"), ("publier", "fin", "")]),
]


def generer(code, titre, couloirs, noeuds, flux):
    rang = {n[0]: i for i, n in enumerate(noeuds)}
    pos = {}
    for nid, typ, _nom, c in noeuds:
        w, h = TAILLE[typ]
        cx = MARGE_X + ENTETE + rang[nid] * COLONNE + 60
        cy = 20 + c * HAUTEUR_COULOIR + HAUTEUR_COULOIR // 2
        pos[nid] = (cx - w // 2, cy - h // 2, w, h)
    largeur = MARGE_X + ENTETE + len(noeuds) * COLONNE + 60
    p, x = f"Process_{code}", []
    x.append(f'<?xml version="1.0" encoding="UTF-8"?>\n<bpmn:definitions {NS} id="Def_{code}" '
             f'targetNamespace="https://vinaitsolution.ca/vinamedic/bpmn" exporter="scripts/generer_bpmn.py" exporterVersion="1">')
    x.append(f'  <bpmn:collaboration id="Collab_{code}">\n    <bpmn:participant id="Part_{code}" name="{escape(titre)}" processRef="{p}" />\n  </bpmn:collaboration>')
    x.append(f'  <bpmn:process id="{p}" name="{escape(titre)}" isExecutable="false">\n    <bpmn:laneSet id="LaneSet_{code}">')
    for i, nom in enumerate(couloirs):
        refs = "".join(f"\n        <bpmn:flowNodeRef>{n[0]}</bpmn:flowNodeRef>" for n in noeuds if n[3] == i)
        x.append(f'      <bpmn:lane id="Lane_{code}_{i}" name="{escape(nom)}">{refs}\n      </bpmn:lane>')
    x.append("    </bpmn:laneSet>")
    entrants = {n[0]: [f"F_{i}" for i, f in enumerate(flux) if f[1] == n[0]] for n in noeuds}
    sortants = {n[0]: [f"F_{i}" for i, f in enumerate(flux) if f[0] == n[0]] for n in noeuds}
    for nid, typ, nom, _c in noeuds:
        io = "".join(f"\n      <bpmn:incoming>{f}</bpmn:incoming>" for f in entrants[nid]) + \
             "".join(f"\n      <bpmn:outgoing>{f}</bpmn:outgoing>" for f in sortants[nid])
        x.append(f'    <bpmn:{typ} id="{nid}" name="{escape(nom)}">{io}\n    </bpmn:{typ}>')
    for i, (s, t, nom) in enumerate(flux):
        n = f' name="{escape(nom)}"' if nom else ""
        x.append(f'    <bpmn:sequenceFlow id="F_{i}"{n} sourceRef="{s}" targetRef="{t}" />')
    x.append("  </bpmn:process>")
    x.append(f'  <bpmndi:BPMNDiagram id="Diagram_{code}">\n    <bpmndi:BPMNPlane id="Plane_{code}" bpmnElement="Collab_{code}">')
    hauteur = len(couloirs) * HAUTEUR_COULOIR
    x.append(f'      <bpmndi:BPMNShape id="Part_{code}_di" bpmnElement="Part_{code}" isHorizontal="true">'
             f'<dc:Bounds x="{MARGE_X - 30}" y="20" width="{largeur}" height="{hauteur}" /></bpmndi:BPMNShape>')
    for i, _ in enumerate(couloirs):
        x.append(f'      <bpmndi:BPMNShape id="Lane_{code}_{i}_di" bpmnElement="Lane_{code}_{i}" isHorizontal="true">'
                 f'<dc:Bounds x="{MARGE_X}" y="{20 + i * HAUTEUR_COULOIR}" width="{largeur - 30}" height="{HAUTEUR_COULOIR}" /></bpmndi:BPMNShape>')
    for nid, typ, _nom, _c in noeuds:
        bx, by, w, h = pos[nid]
        marq = ' isMarkerVisible="true"' if typ == "exclusiveGateway" else ""
        x.append(f'      <bpmndi:BPMNShape id="{nid}_di" bpmnElement="{nid}"{marq}><dc:Bounds x="{bx}" y="{by}" width="{w}" height="{h}" /></bpmndi:BPMNShape>')
    for i, (s, t, _nom) in enumerate(flux):
        sx, sy, sw, sh = pos[s]
        tx, ty, tw, th = pos[t]
        a = (sx + sw, sy + sh // 2) if tx >= sx else (sx, sy + sh // 2)
        b = (tx, ty + th // 2) if tx >= sx else (tx + tw, ty + th // 2)
        points = [a, ((a[0] + b[0]) // 2, a[1]), ((a[0] + b[0]) // 2, b[1]), b]
        wp = "".join(f'<di:waypoint x="{px}" y="{py}" />' for px, py in points)
        x.append(f'      <bpmndi:BPMNEdge id="F_{i}_di" bpmnElement="F_{i}">{wp}</bpmndi:BPMNEdge>')
    x.append("    </bpmndi:BPMNPlane>\n  </bpmndi:BPMNDiagram>\n</bpmn:definitions>\n")
    (SORTIE / f"{code}.bpmn").write_text("\n".join(x), encoding="utf-8")


def main():
    SORTIE.mkdir(parents=True, exist_ok=True)
    for code, titre, couloirs, noeuds, flux in PROCESSUS:
        ids = {n[0] for n in noeuds}
        inconnus = [f for f in flux if f[0] not in ids or f[1] not in ids]
        if inconnus:
            raise SystemExit(f"{code} : flux vers des nœuds inconnus {inconnus}")
        generer(code, titre, couloirs, noeuds, flux)
        print(f"{code}.bpmn : {len(noeuds)} nœuds, {len(flux)} flux, {len(couloirs)} couloirs")


if __name__ == "__main__":
    main()

organisme      = "cisss-cote-nord"
environnement  = "recette"
domaine        = "recette.vinamedic.example"
certificat_arn = "arn:aws:acm:ca-central-1:000000000000:certificate/a-remplacer"
image_api      = "ghcr.io/vinaitsolution/vinamedic-api:a-remplacer"
image_web      = "ghcr.io/vinaitsolution/vinamedic-web:a-remplacer"
oidc_emetteur  = "https://identite.example/realms/vinamedic"
oidc_cles      = "https://identite.example/realms/vinamedic/protocol/openid-connect/certs"
api            = { instances = 1, vcpu = 1024, memoire = 2048 }
web            = { instances = 1, vcpu = 256, memoire = 512 }
base           = { classe = "db.t4g.medium", stockage_go = 20, stockage_max_go = 50 }

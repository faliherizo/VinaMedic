# Dimensionnement : 06_deploiement.md § 4 (hypothèses à confirmer, Q-03).
organisme          = "cisss-cote-nord"
environnement      = "production"
domaine            = "vinamedic.example"
certificat_arn     = "arn:aws:acm:ca-central-1:000000000000:certificate/a-remplacer"
image_api          = "ghcr.io/vinaitsolution/vinamedic-api:a-remplacer"
image_web          = "ghcr.io/vinaitsolution/vinamedic-web:a-remplacer"
oidc_emetteur      = "https://identite.example/realms/vinamedic"
oidc_cles          = "https://identite.example/realms/vinamedic/protocol/openid-connect/certs"
cidr_etablissement = []
nombre_zones       = 3

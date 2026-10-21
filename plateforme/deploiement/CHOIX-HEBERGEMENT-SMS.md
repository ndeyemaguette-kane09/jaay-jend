# Hébergement et SMS : les options et leur coût

Prix relevés en octobre 2026. 1 € = 655,957 FCFA. À revérifier le jour de la commande, les hébergeurs ont augmenté leurs prix deux fois cette année.

## Ce qu'il faut faire tourner

Application web, messagerie, PostgreSQL, RabbitMQ et Caddy, dans le `docker-compose.yml` de ce dossier. Il faut au moins 4 Go de mémoire, 8 Go pour être tranquille.

## Hébergement

| Offre | Machine | Prix par mois | Remarques |
|---|---|---|---|
| OVHcloud VPS-1 | 4 vCPU, 8 Go, 75 Go | 7,79 € HT, environ 5 100 F | Datacenter en France, à environ 100 ms de Dakar. Support et facture en français. |
| Contabo Cloud VPS 10 | 4 vCPU, 8 Go, 75 Go NVMe | 4,50 €, environ 2 950 F (engagement 12 mois) | Le moins cher. Disques et support moins réguliers. |
| Hetzner CPX22 | 2 vCPU, 4 Go | 19,99 €, environ 13 100 F | Les offres économiques ne sont plus commandables. Trop cher maintenant. |

**Recommandation : OVHcloud VPS-1.** Pour 2 000 F de plus par mois que Contabo, on a un hébergeur stable, en français, avec une facture propre. Contabo reste un bon plan B si le budget est serré.

Sauvegardes : `sauvegarder.sh` tourne chaque nuit sur le serveur. Il faut copier les archives ailleurs, une fois par semaine, sur ton Mac.

## SMS

Il y a deux sens.

**SMS sortants** (codes, propositions, confirmations) :

| Solution | Coût | Remarques |
|---|---|---|
| API SMS Orange Sénégal (developer.orange.com) | 500 SMS : 7 500 F (90 jours). 5 000 SMS : 50 000 F. 20 000 SMS : 80 000 F | Paiement par Orange Money. L'abonnement doit être validé par l'équipe Orange Sénégal. Un nom d'expéditeur personnalisé (« JaayJend ») se demande à Orange, souvent avec un RCCM. |
| Téléphone Android + carte SIM (SMS Gateway for Android) | Le prix d'un téléphone d'entrée de gamme, plus un pass SMS | Déjà codé. Le téléphone doit rester allumé et connecté. |
| Twilio et agrégateurs internationaux | 40 à 80 F par SMS | Trop cher pour le pilote. |

**SMS entrants** (OFFRE, OUI, DEMANDES envoyés par les agriculteurs) : l'API Orange ne documente pas la réception. Orange propose une option « SMS réponse » sur demande, sans détail public. Le téléphone Android sait recevoir, et c'est déjà codé (`/sms/android`, signé).

**Recommandation pour le pilote :**
1. Acheter un téléphone Android d'entrée de gamme avec une SIM Orange. Il reçoit les SMS des agriculteurs, et peut aussi envoyer au début. Le serveur doit pouvoir joindre le téléphone : SMS Gateway propose un mode cloud pour ça, à vérifier sur la version installée.
2. Demander l'accès à l'API Orange en parallèle. Quand il est ouvert, passer les envois par Orange (`SMS_OPERATEUR=orange`) : c'est plus fiable qu'un téléphone. Le téléphone ne sert plus qu'à recevoir.

## Volume et budget mensuel du pilote

Avec 41 transactions par mois (le seuil d'équilibre du business plan), compter environ 10 SMS par transaction, plus les codes et les alertes : environ 500 SMS par mois.

| Poste | Par mois |
|---|---|
| Serveur OVH VPS-1 | environ 5 100 F |
| SMS (Orange, 500 par mois) | environ 2 500 F en moyenne |
| Nom de domaine | quelques centaines de francs par mois, selon l'extension (à vérifier chez le registraire) |
| **Total** | **moins de 10 000 F par mois** |

Le téléphone Android est une dépense unique.

## Configurer l'envoi par Orange

Dans `.env` sur le serveur :

```
SMS_OPERATEUR=orange
SMS_ORANGE_IDENTIFIANT=...   (Client ID de l'application Orange Developer)
SMS_ORANGE_SECRET=...        (Client secret)
SMS_ORANGE_NUMERO=2210000    (numéro expéditeur indiqué par Orange pour le Sénégal)
SMS_ORANGE_NOM=JaayJend      (seulement une fois le nom validé par Orange)
```

Puis `./deploiement/publier.sh`.

## Sources

- [Tarifs API SMS Sénégal, Orange Developer](https://developer.orange.com/apis/sms-sn/pricing)
- [Mise en route API SMS Orange](https://developer.orange.com/apis/sms/getting-started)
- [Prix SMS au Sénégal par opérateur, Kolonell](https://kolonell.com/en/blog/sms-marketing-senegal-orange-free-expresso-2026-en)
- [Hausse des prix VPS OVHcloud 2026, Next](https://next.ink/225720/ovhcloud-augmente-fortement-le-prix-de-ses-vps-2026-et-ipv4/)
- [Prix Hetzner 2026](https://agentdeals.dev/hetzner-pricing-2026)
- [Prix Contabo 2026](https://onedollarvps.com/pricing/contabo-pricing)

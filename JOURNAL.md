# Journal des modifications - LaPapeterie-PersoManager-main

Entrées les plus récentes en haut. Voir `CLAUDE.md` : lire après chaque pull, compléter après chaque push.

## 20/12/2026 - 1.9.1 - Yahiito (Claude) : hauts superposés

- T-shirt (chemise, polo, robe, crop top) toujours porté et non retirable ; pull/sweat/veste de sport par-dessus ; doudoune, parka, manteau, imperméable, blazer, veste jean/cuir/costume au-dessus. Pull et veste retirables à l'armoire. Tenues compatibles (celles de la 1.9.0 aussi).
- À la connexion, un personnage sans t-shirt reçoit un t-shirt blanc ; le sweat qu'il portait passe par-dessus.
- Non testé en jeu (compilé Forge et Fabric) : rendu des couches (z-fighting), vue à la 1re personne, capuche sous une doudoune.
- À faire plus tard : zones (ex. dans sa maison) où l'on pourra retirer le t-shirt, etc.

## 20/12/2026 - 1.9.0 - Yahiito (Claude) : armoire et dressings

- Nouveaux blocs (2 de haut) : armoire (fabricable) et 4 dressings (admins) ; collection par joueur, 10 tenues, achat via Économie (dépendance facultative, sans elle : gratuit).
- Changements de comportement : les 651 recettes de vêtements sont supprimées ; vêtements verrouillés hors armoire ; clic droit avec un vêtement = ajout à la collection ; habiller un PNJ est réservé aux admins ; protocole réseau Forge 6.
- Non testé en jeu (seulement compilé, Forge et Fabric). À vérifier dans « Minecolonie - Test » : porter un vêtement, attendre, se reconnecter puis mourir (il doit rester) ; migration avec vêtements portés et en inventaire ; achat qui débite bien le compte.
- Points d'attention : la création du personnage (et après /perso reset) offre toujours 4 vêtements au choix ; tools/gen_clothes.py (ancien générateur) recrée les recettes si on le relance ; textures 512 des 5 meubles pas encore faites pour les packs.

## Reprise du journal (historique récent tiré de git)

- 15/12/2026 - Yahiito : PersoManager 1.8.4 : textures 64x64 seulement, les autres définitions passent par les packs La Papeterie
- 15/12/2026 - Yahiito : README : corrige la mention des anciens mods
- 14/12/2026 - Yahiito : Version 1.8.3 : photo du personnage pour les cartes d'identité et permis (Fabric)
- 14/12/2026 - Yahiito : Version 1.8.2 : les PNJ de Multimédia and More peuvent de nouveau être habillés (Fabric)
- 14/12/2026 - Yahiito : README : MinePhone et CinemaTV réunis dans Multimédia and More
- 09/12/2026 - Bready : Version 1.8.1 : - Icônes d'items plafonnées à 256x256
- 08/12/2026 - Bready : Vêtements 1.8.0 : refonte des textures, couleurs teintes en jeu, ensembles, capuche et casquette
- 07/12/2026 - Bready214 : Version Fabric 1.20.1 dans fabric/
- 06/12/2026 - Yahiito : mods.toml : incompatibilité SPA au format Forge 47 (mandatory=false, aucune version acceptée)
- 06/12/2026 - Yahiito : README : fonctionnalités classées par thème au lieu des nouveautés par version ; ajout de La Papeterie - Temps

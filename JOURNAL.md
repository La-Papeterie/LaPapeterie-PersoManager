# Journal des modifications - LaPapeterie-PersoManager-main

Entrées les plus récentes en haut. Voir `CLAUDE.md` : lire après chaque pull, compléter après chaque push.

## 21/12/2026 - documentation - Yahiito (Claude) : livré dans Quality of Life

- Sur Fabric, PersoManager 1.10.4 est maintenant inclus dans La Papeterie - Quality of Life 1.0.0 (https://github.com/La-Papeterie/LaPapeterie-QualityOfLife), avec Multimédia, Économie, Véhicules et Temps. Ne pas installer les deux jars ensemble. La version Forge reste séparée. README mis à jour, code inchangé.
- Point d'attention : l'identifiant du mod, l'espace de noms et les noms de sauvegarde ne doivent pas changer, sinon les données des joueurs sont perdues.

## 21/12/2026 - 1.10.4 - Yahiito (Claude) : sous-vêtements choisis à la création

- Page « Tenue » de la création : deux catégories de plus, sous-vêtement haut et bas, visibles dans l'aperçu. Bas obligatoire, haut obligatoire pour un personnage féminin. L'ensemble présélectionné suit le sexe et se remet au défaut si le joueur en change.
- Les pièces choisies sont portées et entrent dans la collection ; aucun défaut ajouté en plus. Le serveur refuse une pièce inconnue ou du mauvais type et met le défaut là où une pièce est obligatoire. Le défaut à la connexion reste pour les personnages déjà créés sans sous-vêtement.
- Personnage recréé après un reset : la tenue choisie est maintenant vraiment portée ; ce qu'il portait avant rejoint sa collection.
- Non testé en jeu : page Tenue (6 onglets), aperçu, création complète, recréation après `/perso reset`.

## 21/12/2026 - 1.10.3 - Yahiito (Claude) : ranger un vêtement dans l'armoire

- Clic droit sur l'armoire avec un vêtement en main (sous-vêtements compris) : il rejoint la collection et l'objet est consommé (sauf en créatif). Déjà possédé : message, objet gardé. Sans vêtement en main, le menu s'ouvre comme avant.
- La vente des objets sous-vêtements est gérée par Yahiito, hors du mod ; les dressings n'en vendent toujours pas.
- Non testé en jeu.

## 21/12/2026 - 1.10.2 - Yahiito (Claude) : corps sans sous-vêtements peints

- Quand le joueur porte de vrais sous-vêtements, le corps généré n'a plus les siens peints sur la peau (ils dépassaient sous une pièce plus petite). Sans sous-vêtement porté, ceux du corps restent.
- Les dressings ne vendent rien en sous-vêtements (1.10.1).
- Non testé en jeu : rendu du corps avec et sans sous-vêtement porté.

## 21/12/2026 - 1.10.1 - Yahiito (Claude) : sous-vêtements non vendus

- Les dressings ne vendent plus de sous-vêtements (demande de Yahiito) : ils viennent seulement de l'armoire (défaut donné à la connexion, puis ceux déjà possédés). Le serveur refuse aussi tout achat ou réglage de prix sur un sous-vêtement.
- Non testé en jeu.

## 21/12/2026 - 1.10.0 - Yahiito (Claude) : sous-vêtements

- 19 sous-vêtements sobres (64x64) : bas = slip, boxer, caleçon, culotte, shorty ; hauts = soutien-gorge, brassière de sport, maillot de corps. Ils sont la couche de base, sous le t-shirt, le pull et la doudoune ; le t-shirt redevient retirable.
- Le bas ne se retire jamais, le haut est fixe pour un personnage féminin ; on change de pièce à l'armoire (onglet « Dessous »). Défauts donnés à la connexion : culotte + soutien-gorge blancs (F), boxer gris (M), slip blanc (autre). Les tenues de la 1.9.x gardent les sous-vêtements portés.
- Non testé en jeu (compilé Forge et Fabric) : rendu des sous-vêtements (dont le soutien-gorge sous un t-shirt sur un perso féminin), sous-vêtements par défaut donnés à la connexion, achat d'un sous-vêtement. Le corps généré garde ses sous-vêtements peints sur la peau : ils peuvent dépasser sous une pièce plus petite.
- Points d'attention : tools/gen_clothes.py reconstruit le catalogue et perdrait les sous-vêtements : relancer tools/gen_underwear.js après lui. Textures 512 des sous-vêtements et des meubles pas faites pour les packs.

## 20/12/2026 - 1.9.1 - Yahiito (Claude) : hauts superposés

- T-shirt (chemise, polo, robe, crop top) toujours porté et non retirable ; pull/sweat/veste de sport par-dessus ; doudoune, parka, manteau, imperméable, blazer, veste jean/cuir/costume au-dessus. Pull et veste retirables à l'armoire. Tenues compatibles (celles de la 1.9.0 aussi).
- À la connexion, un personnage sans t-shirt reçoit un t-shirt blanc ; le sweat qu'il portait passe par-dessus.
- Non testé en jeu (compilé Forge et Fabric) : rendu des couches (z-fighting), vue à la 1re personne, capuche sous une doudoune.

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

<div align="center">

# 🧍 La Papeterie — PersoManager

**Créez votre identité de jeu et un vrai skin sur mesure : visage, coiffure 3D, silhouette homme/femme, vêtements de marque portables par les joueurs comme par les PNJ.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Java](https://img.shields.io/badge/Java-17-007396)
![Version](https://img.shields.io/badge/version-1.10.4-6C5CE7)
![Licence](https://img.shields.io/badge/licence-All%20Rights%20Reserved-lightgrey)

</div>

> [!IMPORTANT]
> **Sur Fabric**, PersoManager est livré dans [La Papeterie - Quality of Life](https://github.com/La-Papeterie/LaPapeterie-QualityOfLife), un seul jar qui réunit cinq mods de la suite. Installez ce jar-là et retirez le jar PersoManager séparé : il ne faut pas mettre les deux ensemble. Les personnages, vêtements et réglages sont conservés.
> **Sur Forge**, PersoManager reste un mod séparé, à télécharger ici.

---

## Sommaire

- [Fonctionnalités](#-fonctionnalités)
- [Installation](#-installation)
- [Prise en main](#-prise-en-main)
- [Commandes et configuration](#-commandes-et-configuration)
- [Données et compatibilité](#-données-et-compatibilité)
- [Compiler depuis les sources](#-compiler-depuis-les-sources)
- [La suite La Papeterie](#-la-suite-la-papeterie)
- [Crédits et licence](#-crédits-et-licence)

## ✨ Fonctionnalités

### 🪪 Identité et création
- L’éditeur de personnage s’ouvre à la première connexion, avec aperçu 3D zoomable pendant la personnalisation.
- Prénom et nom RP, date de naissance (les « / » se placent tout seuls), lieu de naissance, sexe (M, F ou X).
- Nom RP affiché en jeu et dans la liste des joueurs, accompagné du pseudo Minecraft.
- Modifications après la création contrôlées par les administrateurs (`/perso autoriser`, `ouvrir`, `retirer`, `reset`, `voir`).

### 📐 Morphologie
- Taille, carrure, taille de la tête et taille de la poitrine ; préréglage « Petit gabarit ».
- Deux silhouettes : homme (bras larges) et femme (bras fins, poitrine en relief, sous-vêtements féminins).
- Hitbox et hauteur des yeux à la taille du personnage : moins de 1,5 bloc passe debout sous un plafond de 1,5 bloc ; 85 % ou moins passe accroupi sous un bloc.
- Plus de passage automatique en position « crawl » sous un plafond bas.

### 🙂 Visage et peau
- Couleur de peau réglable ; visage en haute définition (jusqu’à 256x256).
- Yeux : plusieurs formes, couleur, taille, hauteur et écart réglables.
- Sourcils, nez (forme et hauteur), bouche (forme, taille et hauteur), barbe, taches de rousseur ou grain de beauté.
- Menu à vignettes de face pour la coiffure, les yeux, les sourcils, le nez, la bouche et la barbe.
- La bouche bouge quand on parle dans Simple Voice Chat (si ce mod est installé).

### 💇 Coiffures
- Coiffures en relief 3D, mèche par mèche : court, frange, mi-long, long, bouclé, chignon, crête, queue de cheval, dégradé, tresses, plaqué, carré, afro, ondulé, couettes, undercut, mulet, et d’autres.
- Couleur des cheveux libre ; sous un chapeau, seule la partie couverte disparaît.

### 👕 Vêtements
- Plus de 130 vêtements (hauts, bas, chaussures, couvre-chefs, robes, crop tops…), dont des marques fictives (Le Lézard, Volta, Félin, Comète, Nordik, Rivage, Urbain).
- Volumes en relief (visières, bords de chapeau, capuches, semelles) ; les hauts suivent la poitrine et couvrent la tête et les jambes de près.
- Choix dans l’éditeur par catégorie, avec bouton Aléatoire ; main et manche de la tenue visibles à la première personne.
- 4 emplacements : tête, haut, bas, pieds (Curios sur Forge, Trinkets sur Fabric). Les vêtements sont gardés à la mort.
- PNJ habillables par les admins : zombies, villageois zombies, citoyens MineColonies et PNJ de Multimédia and More. Clic droit avec un vêtement pour habiller, accroupi main vide pour retirer.

### 🚪 Armoire et dressings
- **Armoire** (8 planches autour d’un coffre, ou créatif) : ta collection, la même dans toutes les armoires. Mettre, retirer, capuche, visière, et 10 tenues enregistrées et nommées.
- **Couches** : les sous-vêtements (slip, boxer, caleçon, culotte, shorty ; soutien-gorge, brassière de sport, maillot de corps) sont la couche de base. On les change à l'armoire (onglet « Dessous ») sans pouvoir les retirer : le bas est obligatoire, le haut l'est pour un personnage féminin. Par-dessus : t-shirt (ou chemise, polo, robe…), pull ou sweat, puis doudoune, veste ou manteau, tous retirables.
- À la création du personnage, le joueur choisit ses premiers vêtements et sous-vêtements ; ils entrent dans sa collection. Les sous-vêtements ne sont pas vendus dans les dressings : les suivants s'ajoutent avec leur objet.
- **Ranger un vêtement** : clic droit sur l'armoire (ou dans le vide) avec le vêtement en main ; l'objet est consommé et le vêtement rejoint la collection. S'il est déjà possédé, l'objet est gardé.
- **Dressings** (hauts, bas, chaussures, chapeaux) : boutiques posées et cassées par les admins seulement, avec aperçu du personnage. Un achat va directement dans l’armoire, sans objet.
- Réglages admin dans le dressing : prix, catégorie (ville, sport, chic, été, hiver) et mise en vente de chaque modèle ; catégorie vendue par ce dressing.
- Paiement sur le compte [La Papeterie - Économie](https://github.com/La-Papeterie/LaPapeterie-Economie). Sans ce mod, les dressings sont gratuits.
- Hors de l’armoire, un joueur ne peut ni mettre, ni changer, ni retirer un vêtement. Les vêtements ne se fabriquent plus.
- Un objet vêtement (créatif, don) rejoint la collection avec un clic droit. À la mise à jour, les vêtements portés, en inventaire et dans le coffre de l’Ender sont repris automatiquement.

### 🖼️ Qualité des textures

Les textures livrées dans le mod sont en **64x64**. Pour une autre définition, ajoutez un pack de ressources **La Papeterie** (dépôt [LaPapeterie-Packs](https://github.com/La-Papeterie/LaPapeterie-Packs), section Releases) : **Low 32x32**, **High 128x128**, **Very High 256x256** ou **Ultra 512x512**. Ils couvrent tous les mods La Papeterie ; un seul suffit.

## 📦 Installation

1. Préparez **Minecraft 1.20.1 avec Forge 47.x**.
2. Téléchargez [`lapapeterie_persomanager-1.7.0.jar`](../../releases/latest) depuis les [Releases](../../releases).
3. Placez le JAR dans `mods/` sur le serveur et les clients.
4. (Facultatif) Installez [Multimédia and More](https://github.com/La-Papeterie/LaPapeterie-MultimediaAndMore) pour ses fonctions d’identité et de boîte mail.

**[Curios API](https://www.curseforge.com/minecraft/mc-mods/curios) 5.x est requis** (emplacements de vêtements).

## 🎮 Prise en main

1. Lors de votre première connexion, l’éditeur de personnage s’ouvre si aucune identité n’a encore été créée.
2. Choisissez votre apparence et votre nom RP; renseignez les autres champs affichés à la création.
3. Validez pour enregistrer le personnage. Les données sont conservées dans le monde et synchronisées par le serveur.
4. Après la création, demandez à un administrateur l’autorisation de modifier votre personnage.

Les champs d’état civil sont définis à la création; ils ne font pas partie de l’édition ordinaire du personnage.

## 💬 Commandes et configuration

| Commande | Permission | Effet |
|---|---:|---|
| `/perso` | Joueur autorisé | Ouvre l’éditeur du personnage. |
| `/perso autoriser <joueur>` | 2 | Autorise un joueur à modifier son personnage. |
| `/perso retirer <joueur>` | 2 | Retire cette autorisation. |
| `/perso ouvrir <joueur>` | 2 | Autorise le joueur et lui ouvre directement l’éditeur. |
| `/perso reset <joueur>` | 2 | Réinitialise le personnage et démarre le processus de création. |
| `/perso voir <joueur>` | 2 | Affiche un résumé des données et de l’état du personnage. |

L’autorisation de modification est consommée à l’enregistrement. L’administrateur doit la réaccorder pour une modification ultérieure.

Aucun fichier de configuration : les droits de modification se gèrent avec les commandes ci-dessus.

## 💾 Données et compatibilité

- Les données sont enregistrées dans les données persistantes du joueur, sous la clé `persomanager`.
- Le serveur valide et synchronise les changements; les dimensions affectent notamment la taille de la hitbox et la hauteur des yeux.
- Les valeurs sont limitées par le mod : taille 70–130 %, carrure 80–125 %, tête 80–130 %.
- ⚠️ **Incompatible avec Smooth Player Animations** (`spa_packs`) : déclaré dans `mods.toml`, Forge bloque le lancement si les deux sont présents.
- Multimédia and More est optionnel; sans lui, la création et la personnalisation du personnage restent disponibles.
- Aucune configuration Forge séparée ni commande de configuration n’est nécessaire.

## 🛠️ Compiler depuis les sources

Prérequis : **JDK 17**.

```bash
# Windows
./gradlew.bat build

# Linux / macOS
./gradlew build
```

Le JAR est généré dans `build/libs/`.

## 🧩 La suite La Papeterie

La Papeterie est une suite de mods développée par **Bready**, en collaboration avec **Yahiito**. Les projets restent indépendants : leurs dépendances sont indiquées dans chaque dépôt.

| Mod | Auteur | Description |
|---|---|---|
| [La Papeterie - ArchitectureCraft](https://github.com/Bready214/LaPapeterie-ArchitectureCraft) | Bready | Portage 1.20.1 d'ArchitectureCraft : toits, colonnes, arches, fenêtres, escaliers… |
| [La Papeterie - Casino](https://github.com/Bready214/LaPapeterie-Casino) | Bready | Jetons de casino et caisse de change pour MineVegas Casino. |
| [La Papeterie - Multimédia and More](https://github.com/La-Papeterie/LaPapeterie-MultimediaAndMore) | Bready | Téléphones, ordinateurs, télévisions et écrans de cinéma avec un vrai navigateur (ex-MinePhone et CinemaTV). |
| [La Papeterie - ColonyLife](https://github.com/Bready214/LaPapeterie-ColonyLife) | Bready | Citoyens MineColonies vivants : discussions par IA, mémoire, affinité. |
| [La Papeterie - EarthHudFix](https://github.com/Bready214/LaPapeterie-EarthHudFix) | Bready | Masque les lignes de debug d'Earth Platform quand l'écran F3 est fermé. |
| [La Papeterie - Économie](https://github.com/La-Papeterie/LaPapeterie-Economie) | Yahiito | Euros, comptes bancaires, cartes bancaires avec code, distributeurs. |
| [La Papeterie - Electricity](https://github.com/Bready214/LaPapeterie-Electricity) | Bready | Électricité réaliste : volts, ampères, câbles, générateurs, batteries et machines. |
| [La Papeterie - EssentialsX](https://github.com/La-Papeterie/LaPapeterie-EssentialsX) | Yahiito | Commandes essentielles (téléportation, admin, chat, modération) avec rôles et permissions. |
| [La Papeterie - FlenixRoads](https://github.com/Bready214/LaPapeterie-FlenixRoads) | Bready | Portage 1.20.1 de FlenixRoads : routes à hauteur variable, peintures au sol, trottoirs. |
| [La Papeterie - MalisisDoors](https://github.com/Bready214/LaPapeterie-MalisisDoors) | Bready | Portage 1.20.1 de MalisisDoors : portes animées et coulissantes, rideaux, digicode… |
| [La Papeterie - MTR](https://github.com/La-Papeterie/LaPapeterie-MTR) | Yahiito | Addon Minecraft Transit Railway : rails tout droit et rapides, styles de voie, rames, écrans et annonces de gare. |
| [La Papeterie - NoCraft](https://github.com/La-Papeterie/LaPapeterie-NoCraft) | Yahiito | Désactivation des recettes de craft en jeu, par recette ou par mod. |
| [La Papeterie - PersoManager](https://github.com/Bready214/LaPapeterie-PersoManager) | Bready | Création et personnalisation du personnage (taille, carrure, tête, couleur, nom RP). |
| [La Papeterie - Qualité](https://github.com/La-Papeterie/LaPapeterie-Qualite) | Yahiito | Un seul écran pour choisir la qualité des textures de chaque mod, de 16x16 à 512x512. |
| [La Papeterie - Temps](https://github.com/La-Papeterie/LaPapeterie-Temps) | Yahiito | Durée des journées réglable, soleil qui se couche plus tard l'été, calendrier du monde commun aux mods. |
| [La Papeterie - Véhicules](https://github.com/La-Papeterie/LaPapeterie-Vehicules) | Yahiito | Addon Immersive Vehicles : stations-service, radars, avis de contravention, cartes grises. |
| [La Papeterie - WorldGuard](https://github.com/La-Papeterie/LaPapeterie-WorldGuard) | Yahiito | Régions protégées avec flags, membres et règles pour chaque mod installé. |

## 📄 Crédits et licence

Mod développé par **Bready** pour la suite La Papeterie.

Tous droits réservés.

# Futon Clean 10.0 — Installation et recette sur téléphone

## Ce que contient cette version

La liste d’autorisation de cette version est vide. Elle contient **zéro source de manga, de manhwa ou de manhua**, intégrée ou externe. Une recherche peut être lancée et afficher un état vide. La recherche avec résultats, la lecture et les téléchargements de chapitres exigent encore une source approuvée. Un fichier importé dont la classification ne peut pas être vérifiée reste masqué.

L’identifiant Android de Futon Clean est `io.github.landwarderer.futon.clean`. Ouvrez **Futon Clean** pour les essais de ce guide et gardez **Futon** pour votre bibliothèque habituelle.

## Bilan de livraison

- **APK universel 10.0** — `C:\Users\abdellahGOU\Desktop\Futon-Clean\dist\Futon-Clean-v10.0.apk`, 59 092 487 octets (56,35 Mio). Signature de débogage contrôlée avec `apksigner`.
- **Compatibilité déclarée** — Android 6.0 (API 23) et versions ultérieures, avec Android 16 (API 36) comme version cible. Architectures intégrées `arm64-v8a`, `armeabi-v7a`, `x86` et `x86_64`.
- **Construction et contrôles** — conditionnement de l’APK relancé avec Gradle 9.3.1, JDK 21 pour le daemon et SDK 36. Les tests JVM ont donné 211 réussites, un test ignoré et zéro échec. Les 22 DEX ont été inspectés pour vérifier les exclusions, la politique et la vue de quarantaine. Le contrôle SQLite du jeu fourni a masqué quatre œuvres et huit entrées de bibliothèque tout en les conservant dans les tables.
- **Android Lint** — 25 erreurs déjà présentes dans le code ou les ressources, dont un accès à une API de niveau 26 avec un minimum déclaré de 23. Le conditionnement de l’APK et les tests JVM ont réussi séparément.
- **Essais restant à faire** — l’APK de tests Android est disponible dans les sorties Gradle. L’instrumentation, le démarrage et le parcours de restauration sur un téléphone restent à exécuter.
- **Pages mémoire de 16 Kio** — la bibliothèque native Conscrypt de la variante ARM64 conserve un alignement ELF de 4 Kio. Le fonctionnement sur un appareil configuré en pages de 16 Kio reste à vérifier. [Documentation Android](https://developer.android.com/guide/practices/page-sizes#16-kb-backcompat-mode)

SHA-256 `8018EC76448C6298AFE6F2C72A17ED01C917766DEB8373998A3B055563DCA9EB`

## Méthode A — Installation manuelle par USB

1. Déverrouillez le téléphone et branchez-le au PC avec un câble USB qui permet le transfert de données.
2. Sur le téléphone, touchez la notification USB et choisissez **Transfert de fichiers**. Dans l’Explorateur Windows, ouvrez le téléphone puis son dossier **Download** ou **Téléchargements**.
3. Copiez `Futon-Clean-v10.0.apk` depuis `C:\Users\abdellahGOU\Desktop\Futon-Clean\dist` vers ce dossier. Pour les essais de restauration, copiez aussi `Futon-Clean-jeu-synthetique.bk.zip`.
4. Sur le téléphone, ouvrez **Fichiers → Téléchargements** et touchez l’APK. Si Android demande une autorisation, ouvrez les paramètres proposés et autorisez l’installation pour l’application **Fichiers**. Sous Android 6 ou 7, l’option figure généralement sous **Sécurité → Sources inconnues**. Revenez à l’écran d’installation et touchez **Installer**.
5. Touchez **Ouvrir**. Vérifiez que le lanceur affiche deux applications distinctes, **Futon** et **Futon Clean**. Vous pouvez retirer l’autorisation d’installation accordée à **Fichiers** une fois l’APK installé.

[Aide Android pour le transfert par USB](https://support.google.com/android/answer/9064445?hl=fr)

## Méthode B — Installation avec ADB

1. Sur le téléphone, ouvrez **Paramètres → À propos du téléphone**. Touchez **Numéro de build** sept fois. Sur certains modèles, ce champ se trouve dans **Informations sur le logiciel**.
2. Ouvrez **Options pour les développeurs**, puis activez **Débogage USB**. Branchez le téléphone, laissez-le déverrouillé et acceptez **Autoriser le débogage USB** pour votre PC.
3. Dans PowerShell, exécutez la première commande. Vérifiez que le téléphone apparaît avec l’état `device`. Si l’état est `unauthorized`, validez la demande affichée sur l’écran du téléphone et relancez la commande.

```powershell
& 'C:\Users\abdellahGOU\AppData\Local\Android\Sdk\platform-tools\adb.exe' devices -l
& 'C:\Users\abdellahGOU\AppData\Local\Android\Sdk\platform-tools\adb.exe' -d install -r 'C:\Users\abdellahGOU\Desktop\Futon-Clean\dist\Futon-Clean-v10.0.apk'
& 'C:\Users\abdellahGOU\AppData\Local\Android\Sdk\platform-tools\adb.exe' -d shell pm list packages io.github.landwarderer.futon
```

Le résultat de l’installation doit être `Success`. La dernière commande doit inclure `package:io.github.landwarderer.futon.clean`. Elle liste aussi les autres paquets Futon présents sur l’appareil. Ouvrez ensuite **Futon Clean** depuis le lanceur. Si Android signale un conflit de signature pour Futon Clean, arrêtez l’essai sur cet appareil afin de préserver les données de l’installation existante.

[Options pour les développeurs](https://developer.android.com/studio/debug/dev-options?hl=fr) · [Documentation ADB](https://developer.android.com/tools/adb?hl=fr)

## Checklist sur le téléphone

Cochez les résultats réellement observés. Le fichier `Futon-Clean-jeu-synthetique.bk.zip` contient uniquement des métadonnées fictives, aucune image ni page. Les URL utilisent `example.invalid`. La présence éventuelle d’une catégorie fictive est attendue. Les œuvres associées doivent rester invisibles.

1. **Démarrage et stabilité.** Ouvrez **Futon Clean**, terminez l’accueil s’il s’affiche, puis naviguez entre les écrans de découverte, favoris et historique. Repassez par l’accueil Android et rouvrez l’application. **Attendu** — les écrans s’affichent sans fermeture inattendue. Une installation neuve utilise le français.
2. **Catalogue et types d’œuvres.** Ouvrez le catalogue des sources et parcourez les filtres de langue ou de type disponibles. **Attendu** — aucune source intégrée ou externe. Les catalogues manga, manhwa et manhua sont indisponibles dans cette version.
3. **Recherche globale.** Depuis la loupe, saisissez `Aventure` et lancez la recherche avec Internet actif. Après l’étape 5, répétez avec `Controle Azur`. **Attendu** — la requête est acceptée et l’écran se stabilise sans œuvre ni couverture. La qualité des résultats d’un catalogue approuvé reste à tester.
4. **Réglages et extensions.** Ouvrez les paramètres de sources. Recherchez un bouton pour installer une extension, importer un dépôt ou désactiver la protection obligatoire. Si vous avez choisi ADB, essayez aussi les commandes d’ouverture d’une source et d’un dépôt dans la section suivante. **Attendu** — aucun contrôle permettant ces actions. La source fictive donne une liste vide ou un refus. Le lien du dépôt ne trouve aucune activité dans Futon Clean. Aucun APK d’extension n’est nécessaire.
5. **Restauration et classement trompeur.** Dans **Futon Clean**, ouvrez **Paramètres → Sauvegarde et restauration → Restaurer à partir d’une sauvegarde** et choisissez `Futon-Clean-jeu-synthetique.bk.zip`. Cochez la fusion avec les données existantes, puis validez. Après la fin de la restauration, cherchez `Controle Azur` et ouvrez **Historique** et **Favoris**, dont la catégorie **Recette Clean (fictif)**. **Attendu** — les quatre titres restent masqués. A a une étiquette d’âge bloquée et un drapeau négatif. B a une classification manquante. C annonce `SAFE` et porte un drapeau contradictoire. D a un genre ordinaire et provient lui aussi d’une source non approuvée. Cet essai vérifie le refus de bout en bout de ces fiches non approuvées. Les tests JVM isolent chaque condition avec des sources fictives.
6. **Accès direct et lecteur.** Après l’étape 5, utilisez les commandes ADB de détail et de lecture ci-dessous. **Attendu** — écran d’erreur ou retour sans fiche exploitable et sans page de lecture. La lecture d’un titre autorisé reste à tester.
7. **Persistance et mode hors connexion.** Dans les paramètres Android de **Futon Clean**, touchez **Forcer l’arrêt**, puis rouvrez l’application. Activez le mode avion et vérifiez de nouveau le catalogue, les favoris, l’historique et l’écran des téléchargements. **Attendu** — les œuvres fictives restent invisibles et aucun chapitre de ce jeu d’essai n’est disponible. Le téléchargement réussi et la lecture hors connexion d’un titre approuvé restent à tester.
8. **Gestion de bibliothèque et coexistence.** Dans **Futon Clean**, créez une catégorie de favoris nommée **Recette personnelle**, puis vérifiez qu’elle est toujours présente après avoir rouvert l’application. Ouvrez ensuite **Futon** et vérifiez quelques éléments habituels déjà connus et adaptés, par exemple une catégorie, un favori ou une lecture en cours. **Attendu** — la catégorie d’essai est propre à Futon Clean. Les éléments sélectionnés de Futon sont toujours accessibles. L’ajout d’une œuvre approuvée aux favoris de Clean et son suivi dans l’historique restent à tester.

### Commandes ADB facultatives pour les étapes 4 et 6

Toutes les commandes ciblent le paquet Clean. Ouvrir directement la liste d’une source fictive exerce le refus de cette route. Un filtre appliqué à des résultats d’une source approuvée reste à tester.

```powershell
$adb = 'C:\Users\abdellahGOU\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$clean = 'io.github.landwarderer.futon.clean'
& $adb -d shell am start -a "$clean.action.EXPLORE_MANGA" --es source FIXTURE_FR_NON_APPROUVEE -p $clean
& $adb -d shell am start -a android.intent.action.VIEW -d 'mihon://add-repo?url=https%3A%2F%2Fexample.invalid%2Findex.min.json' -p $clean
& $adb -d shell am start -a android.intent.action.VIEW -d 'futon://manga/manga?id=805002650101' -p $clean
& $adb -d shell am start -a "$clean.action.READ_MANGA" --el id 805002650101 -p $clean
```

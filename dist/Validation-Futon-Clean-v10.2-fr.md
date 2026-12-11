# Vérifier Futon Clean 10.2

1. Copiez `Futon-Clean-v10.2.apk` dans **Téléchargements** sur le téléphone. Ouvrez-le pour mettre à jour **Futon Clean**. La signature et l’identifiant d’application correspondent à la version 10.1.
2. Dans **Explorer**, ouvrez la source **Pepper&Carrot**. Le catalogue affiche la série de David Revoy. Recherchez `pepper et carrot` dans cette source puis `Pepper` dans la recherche globale. Les deux recherches retrouvent la série.
3. Cette fiche contient **Potion d’envol**, **Les potions arc-en-ciel** et **L’ingrédient secret**. Ouvrez le premier épisode. Les pages françaises s’affichent directement dans le lecteur.
4. Activez le mode avion, relancez Futon Clean et ouvrez un autre épisode. Les pages sont incluses dans l’APK et restent disponibles hors ligne.
5. Depuis la fiche de la série, choisissez **Télécharger** puis un épisode et le format **CBZ**. Lancez le téléchargement. Il crée une copie des pages autorisées dans la destination choisie. Le lecteur hors ligne fonctionne déjà avec les pages incluses.
6. Recherchez `Œuvre synthétique inconnue`, puis essayez d’ajouter le dépôt `https://example.invalid/index.min.json`. La recherche ne renvoie aucune œuvre et le dépôt est refusé.
7. **ONO · Sélection Futon Clean** propose une fiche qui ouvre le site de l’éditeur. Cette source ne propose pas de chapitres dans Futon Clean.

Pour une mise à jour par ADB, avec le débogage USB actif et l’ordinateur autorisé sur le téléphone :

```powershell
$adb = 'C:\Users\abdellahGOU\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb devices
& $adb install -r 'C:\Users\abdellahGOU\Desktop\Futon-Clean\dist\Futon-Clean-v10.2.apk'
```

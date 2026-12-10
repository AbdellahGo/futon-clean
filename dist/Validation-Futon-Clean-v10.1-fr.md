# Futon Clean 10.1

## Mettre à jour sur Android

1. Copiez `Futon-Clean-v10.1.apk` dans le dossier **Téléchargements** du téléphone via USB en mode **Transfert de fichiers**.
2. Ouvrez le fichier depuis l’application **Fichiers**, puis acceptez la mise à jour de **Futon Clean**. Si Android demande l’autorisation d’installer depuis cette application, accordez-la pour terminer l’installation.
3. Lancez **Futon Clean**. Vous pouvez effectuer la mise à jour directement depuis 10.0 avec le même certificat de signature.

Avec le débogage USB activé et l’ordinateur autorisé sur le téléphone, vous pouvez également lancer ces commandes PowerShell.

```powershell
$adb = 'C:\Users\abdellahGOU\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb devices
& $adb install -r 'C:\Users\abdellahGOU\Desktop\Futon-Clean\dist\Futon-Clean-v10.1.apk'
& $adb shell dumpsys package io.github.landwarderer.futon.clean | Select-String 'versionName='
```

Le résultat attendu est `Success` et `versionName=10.1`.

## Vérifier le catalogue et la protection

1. Dans **Explorer**, ouvrez **ONO · Sélection Futon Clean**. La source contient une seule œuvre intitulée **Les Sœurs Grémillet**.
2. Dans la source, recherchez `gremillet`. Faites la même recherche depuis la recherche globale. Les deux recherches doivent afficher cette œuvre, même avec la saisie sans accent.
3. Recherchez `Œuvre synthétique inconnue` dans les deux écrans. Aucun résultat distant ne doit apparaître.
4. Ouvrez la fiche de la série et appuyez sur **Lire sur le site de l’éditeur**. Android doit ouvrir la page officielle de la série chez ONO. Les choix de lecture et les éventuels achats se font chez ONO. La protection de Futon Clean s’applique à son propre catalogue.
5. Fermez puis relancez Futon Clean. Refaites les deux recherches. La sélection doit rester identique et aucun réglage ne doit permettre de désactiver la protection obligatoire.
6. Si un écran propose l’ajout d’un dépôt externe, saisissez `https://example.invalid/index.min.json`. Le dépôt doit être refusé. Ce test n’exige aucun téléchargement.

Cette source propose la recherche et la fiche de série dans Futon Clean. Les chapitres, les téléchargements et le suivi de lecture sont gérés par le service éditeur. Les favoris persistants de Futon Clean restent indisponibles pour cette sélection. Les anciennes données de sauvegarde restent conservées en quarantaine.

# French publisher access review

Reviewed on 10 December 2026 for Futon Clean 10.1. The review used public terms, publisher help and catalogue text, and parser source code. No extension APKs or chapter images were used.

See the [10.2 native source audit](futon-clean-native-sources.md) for additional candidates and the licensed French webcomic integrated for native reading.

## ONO

ONO documents reading on its website and apps. Its terms describe free content, Coin and subscription access, and publisher-controlled streaming and temporary downloads. They prohibit framing and in-line linking. Futon Clean hands a public series URL to Android as a regular external link. ONO controls the reader, account, purchases and any content displayed after the handoff. [ONO terms, sections 5 and 11](https://www.ono.live/cgu) · [ONO reading help](https://support.ono.live/support/solutions/articles/12000091986-comment-lire-des-webtoons-sur-ono-)

The Keiyoushi French ONO extension targets the Mihon API. It uses ONO's web catalogue and viewer internals, including automatic age confirmation. Its catalogue and details models do not supply a verified per-work suitability rating. No publisher-supported interface for a third-party reader was verified. The extension is excluded. [French extension source](https://github.com/keiyoushi/extensions-source/tree/main/src/fr/ono)

The sole approved edition is the completed French webtoon **Les Sœurs Grémillet**. ONO identifies the exact edition, authors, genres and Dupuis's *Tous Publics* collection. Dupuis corroborates the classification on the matching first album and recommends it from age six. That reading-age recommendation is separate from the publisher's audience category. The approval is for this exact digital edition, with independently written catalogue copy and fixed metadata. An ONO listing, genre or collection label by itself never approves another work. [ONO series](https://www.ono.live/webtoon/les-soeurs-gremillet) · [Matching Dupuis album](https://www.dupuis.com/les-soeurs-gremillet/bd/les-soeurs-gremillet-tome-1-le-reve-de-sarah/83081)

## WEBTOON France

The vendored dependency's original full bundle contains both `WEBTOONS_FR` and `LINEWEBTOONS_FR`. A separate Keiyoushi extension serves multiple languages through the Mihon API. Neither the pinned built-in adapters' rating behavior nor that extension's installation establishes verified French per-series All Ages evidence. WEBTOON has published French age categories, and CANVAS ratings start from a creator questionnaire. The French terms restrict unauthorized automated collection. No publisher-authorized reader integration or exact French edition suitable for this build was verified. [WEBTOON French terms](https://www.webtoons.com/fr/terms) · [French rating rollout](https://www.webtoons.com/fr/notice/detail?noticeNo=3611) · [CANVAS criteria](https://webtoon.zendesk.com/hc/fr/articles/19316005542548-Directives-relatives-%C3%A0-la-classification-du-contenu-par-%C3%A2ge) · [Extension source](https://github.com/keiyoushi/extensions-source/tree/main/src/all/webtoons)

## MANGA Plus

Shueisha publishes a content-rating guide and offers French editions. The full parser bundle's French `MANGAPLUSPARSER_FR` assigns no age rating. Its viewer uses an undocumented interface and handles protected page data. The separate Keiyoushi extension targets Mihon and is multilingual. No authorized third-party chapter interface or independently verified All Ages label bound to an exact French edition was established. The adapters and all their language variants stay excluded. [Shueisha terms](https://mangaplus.shueisha.co.jp/static/terms/eng/) · [Rating guide](https://mangaplus.shueisha.co.jp/rating/eng/) · [French store listing](https://apps.apple.com/fr/app/manga-plus-by-shueisha/id1442476536) · [Extension source](https://github.com/keiyoushi/extensions-source/tree/main/src/all/mangaplus)

## Mangas.io

Mangas.io has French manga, manhua and webtoons. Its own clients use title-level age guidance and server-side parental controls. Absence of a 16+ marker does not establish All Ages eligibility. Its official website and apps implement account and subscription access. Its terms describe technical protections and restrict downloads. No matching parser was located in the pinned parser snapshot or reviewed Keiyoushi index. No public reader integration or exact All Ages evidence sufficient for this fork was verified. [Mangas.io catalogue](https://www.mangas.io/) · [Parental controls](https://www.mangas.io/controle-parental) · [Terms](https://www.mangas.io/cgu) · [Extension index reviewed](https://github.com/keiyoushi/extensions/blob/repo/index.html)

## Runtime boundaries

- The built-in source `ONO_FR_CURATED` serves only the reviewed edition. The application does not contact ONO to search, discover works, fetch covers or stream pages.
- Every result must match compiled edition data and pass the existing mandatory policy. A copied ID, altered title, missing metadata, injected URL or non-empty chapter list does not acquire the publisher evidence. Direct in-app links resolve against exact approved series paths.
- Use **Lire sur le site de l’éditeur** on the details page. The OS opens the official series URL in a handler such as the browser. The site can display its own navigation and recommendations outside Futon Clean's protection.
- This source has no native chapters, downloads, reading history or persistent favourites. Restored data stays quarantined. No external repository or extension is required.
- Check the exact series URL, the publisher classification, any changes to the edition and the publisher's access terms before reusing or extending approval. The packaged evidence is a snapshot and cannot detect publisher reclassification automatically. Remove an entry if that evidence no longer holds.

# Store listing

The texts and images of the store pages live in `fastlane/metadata/android/`, one folder per locale: `en-US`, `fr-FR`, `de-DE`, `it-IT` and `es-ES`. F-Droid and IzzyOnDroid read them from the repository. Google Play doesn't: copy them into Play Console by hand.

## Texts

| File | Limit | In Play Console |
| --- | --- | --- |
| `title.txt` | 30 characters | App name |
| `short_description.txt` | 80 characters | Short description |
| `full_description.txt` | 4000 characters | Full description |
| `changelogs/<versionCode>.txt` | 500 characters | Release notes |

They speak to the couple, in the plural where the language has one. They say that the rare cards are cheekier and that the app is meant for adults: declare the same in each store's content rating.

F-Droid marks the app as using non-free assets, because the license of the cards forbids selling and modifying them: see [LICENSING.md](../LICENSING.md).

## Images

| File | Size | Notes |
| --- | --- | --- |
| `images/icon.png` | 512 by 512 | In `en-US` only, the other locales fall back to it |
| `images/featureGraphic.png` | 1024 by 500 | No transparency |
| `images/phoneScreenshots/1.jpg` to `8.jpg` | 1080 by 1920 | Shown in that order |

The screenshots are real captures of the app, each under a short title and with an emoji from the deck as a sticker. The titles and the descriptions joke the way the cards do: deadpan, a little cheeky, never explicit. Keep to what Google Play asks for: titles within the top fifth of the image, no "best", "free" or "download now", no store badge, and only a mild rare card, since stores review these images. When a screen changes, redo its image in all five languages.

## Video

Google Play takes the address of a YouTube video, one per language. The video must be public or unlisted, not age-restricted, open to embedding, and without ads. Google Play starts it muted, so the titles on screen have to be enough to follow it. For F-Droid, put the same address in `video.txt`, next to `title.txt`.

## Screenshot descriptions

Play Console has a field for the description of each screenshot, read aloud by screen readers.

### English

1. A drawn card, Staring contest, with the Skip and Play buttons
2. The home screen with the Home and Outdoor piles
3. The card Plant killer swiped to the right, with a Play badge
4. A panel explaining the card The school of shins in plain words
5. A rare card, Spin cycle, with an iridescent picture
6. The Collection, with found cards in color and the others as question marks
7. Two phones, one of them showing In sync with Alex
8. The home screen in five color looks, fanned out like cards

### French

1. Une carte tirée, Hypnose oculaire, avec les boutons Passer et Jouer
2. L'écran d'accueil avec les pioches Domicile et Extérieur
3. La carte Tueur de plantes glissée vers la droite, avec le badge Jouer
4. Un panneau qui explique clairement la carte École du tibia
5. Une carte rare, Cycle essorage, à l'image irisée
6. La Collection : cartes trouvées en couleur, les autres en points d'interrogation
7. Deux téléphones, dont l'un affiche Synchronisé avec Alex
8. L'écran d'accueil en cinq jeux de couleurs, en éventail comme des cartes

### German

1. Eine gezogene Karte, Augenhypnose, mit den Buttons Weiter und Spielen
2. Der Startbildschirm mit den Stapeln Zuhause und Draußen
3. Die Karte Pflanzenkiller wird nach rechts gewischt, mit dem Symbol Spielen
4. Ein Fenster erklärt die Karte Schienbein-Schule im Klartext
5. Eine seltene Karte, Schleudergang, mit schillerndem Bild
6. Die Sammlung: gefundene Karten in Farbe, die anderen als Fragezeichen
7. Zwei Handys, auf einem steht Synchron mit Alex
8. Der Startbildschirm in fünf Farbvarianten, aufgefächert wie Karten

### Italian

1. Una carta pescata, Ipnosi oculare, con i pulsanti Salta e Gioca
2. La schermata iniziale con i mazzi Casa e Fuori
3. La carta Killer di piante trascinata a destra, con il simbolo Gioca
4. Un pannello spiega in parole povere la carta Scuola di stinchi
5. Una carta rara, Centrifuga, con un'immagine iridescente
6. La Collezione: carte trovate a colori, le altre come punti interrogativi
7. Due telefoni, uno mostra Sincronizzato con Alex
8. La schermata iniziale in cinque combinazioni di colori, a ventaglio

### Spanish

1. Una carta sacada, Hipnosis ocular, con los botones Pasar y Jugar
2. La pantalla de inicio con los montones Casa y Fuera
3. La carta Asesino de plantas deslizada a la derecha, con el símbolo Jugar
4. Un panel explica con claridad la carta Escuela de espinillas
5. Una carta rara, Centrifugado, con una imagen iridiscente
6. La Colección: cartas encontradas en color, las demás como interrogantes
7. Dos móviles, uno muestra Sincronizado con Alex
8. La pantalla de inicio en cinco combinaciones de colores, en abanico

# Debarker

Ein NeoForge-Mod für Minecraft 26.3. Der Entrinder wandelt Vanilla-Holz
im Verhältnis 1:1 in die entrindete Variante um.

## Voraussetzungen und Start

- Java 25 (ein passendes JDK kann bei Bedarf von Gradle bereitgestellt werden)
- Minecraft 26.3 und NeoForge 26.3.0.119

Im Projektverzeichnis unter Windows:

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

Die fertige Mod-JAR liegt unter `build/libs/`. Der Gradle Wrapper verwendet die
regulären Gradle-Caches; andere Projekte und deren Konfiguration werden nicht
verändert.

Im Spiel mit aktivierten Cheats: `/give @s debarker:debarker`. Der Block ist
auch im Kreativ-Inventar unter Funktionsblöcken erhältlich.

An der Werkbank wird der Entrinder folgendermaßen hergestellt:

| Stamm | Steinsäge | Stamm |
|---|---|---|
| Eisenbarren | Eisenaxt | Eisenbarren |
| Stamm | Redstone-Fackel | Stamm |

Die Stämme können beliebig gemischt werden; die Zutaten einschließlich der Axt
werden verbraucht. Das Rezeptbuch schaltet das Rezept frei, sobald jede der fünf
Zutatenarten mindestens einmal im Inventar war. Beim Herstellen gibt es den
Fortschritt „Ab die Rinde!“.

## Bedienung

Per Rechtsklick das Inventar öffnen und einen Holzstapel in den linken Slot
der Holz-und-Metall-Oberfläche legen. Leere Maschinen-Slots zeigen beim
Darüberfahren mit leerem Mauszeiger einen Hinweis; belegte Slots zeigen den
normalen Item-Tooltip. Der Entrinder verarbeitet automatisch
ein Stück nach dem anderen:
jeweils nach 20 Spielticks (normalerweise eine Sekunde) kommt ein Stück
rechts hinzu. Der Balken an der Maschine zeigt den Fortschritt des aktuellen Stücks; während der
Verarbeitung bewegt sich die Säge. Ein voller Stapel benötigt somit
normalerweise 64 Sekunden, solange der Chunk geladen ist. Die Maschine benötigt
keinen Brennstoff.
Ist der Ausgabeslot voll oder enthält ein anderes Item, pausiert sie und
verbraucht nichts. Sobald Platz für das passende Ergebnis frei ist, läuft sie
weiter. Trichter führen oben oder seitlich Holz zu und entnehmen das Ergebnis
unten. Zum Abbau mit Block-Drop wird mindestens eine Eisenspitzhacke benötigt;
die Inventarinhalte fallen beim Abbau unabhängig vom Werkzeug heraus.

Das Holz im Eingabeslot ragt als Stamm aus dem vorderen Einschub heraus. Es bleibt
auch bei blockierter Ausgabe zu sehen und verschwindet, sobald die Eingabe leer ist.
Der Überstand ist rein optisch und kann sich mit benachbarten Blöcken überlappen.

Die Zuordnungen entsprechen den Vanilla-Axt-Umwandlungen von Minecraft 26.3,
einschließlich Nether-Stämmen und Bambusblöcken. Sie sind derzeit fest im Code
hinterlegt; Holz anderer Mods wird noch nicht unterstützt.

Automatisierter Funktionstest: `.\gradlew.bat runGameTestServer`.

## Lizenz

MIT, siehe [LICENSE](LICENSE). Die Gradle-Wrapper-Dateien behalten ihre
jeweilige ursprüngliche Lizenz.
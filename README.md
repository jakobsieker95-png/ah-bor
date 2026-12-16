# HugoAHAssistant – Inventar-Aufteilung (Minecraft 26.2)

Diese Version ergänzt die bisherige UI um eine Inventar-Suche über alle 36 Spieler-Inventarplätze und eine Aufteilung in Angebotsgrößen (z. B. 150 Items bei Größe 64: 64 + 64 + 22; Größe 1: 150 Einzelangebote).

## Build

Im Repository muss der vorhandene GitHub-Workflow unter `.github/workflows/build.yml` erhalten bleiben. Danach in GitHub Actions den Build starten und das JAR-Artefakt herunterladen.

## Hinweise

- Für die Aufteilung werden normale Inventar-Klickaktionen verwendet; es werden keine Items clientseitig gelöscht oder gedroppt.
- Ein freier Hotbar-Platz ist erforderlich, damit ein Teilstack als Verkaufsstack ausgewählt werden kann.
- Der Mod sendet `/ah sell <Preis>` und wartet zwischen Angeboten. Ob HugoSMP das Angebot annimmt und den Stack entfernt, entscheidet ausschließlich der Server.
- Bitte zuerst mit einem kleinen, entbehrlichen Stack testen. Die genaue Server-Antwort des AH-Plugins ist nicht bekannt; deshalb kann der Mod die Annahme nicht zuverlässig anhand einer spezifischen Chatmeldung verifizieren.

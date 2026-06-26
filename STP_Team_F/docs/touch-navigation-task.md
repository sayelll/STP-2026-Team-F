# Aufgabendokument: Umstellung der Projektionsnavigation auf Finger-Touch-Erkennung

## Ziel

Die bisherige Navigation auf der Projektionsflaeche wird aktuell ueber einen gedruckten ArUco-Marker umgesetzt. Diese Eingabe soll durch eine kamerabasierte Finger-Touch-Erkennung ersetzt werden.

Der grundlegende Ablauf der Navigation bleibt erhalten:

1. Kamera-Frame erfassen.
2. Eingabeposition auf der Projektionsflaeche bestimmen.
3. Position in Spiel-/UI-Koordinaten umrechnen.
4. Pruefen, ob ein registrierter Projektionsbutton getroffen wird.
5. Button nach definierter Haltezeit ausloesen.

Der Unterschied liegt nur in der Erkennung der Eingabeposition: Statt der Mitte eines ArUco-Markers wird die Spitze eines ausgestreckten Zeigefingers verwendet.

## Zentrale Annahme

Die Navigation basiert auf echtem Beruehren oder sehr nahem Tippen auf die Projektionsflaeche.

Nicht unterstuetzt wird:

- Zeigen aus der Luft.
- Interaktion mit der Hand ausserhalb der Projektionsflaeche.
- Berechnung einer Zeigerichtung oder eines Schnittpunkts zwischen Fingerlinie und Projektionsflaeche.

Diese Einschraenkung ist bewusst gewaehlt, weil sie die Geometrie deutlich vereinfacht. Die Fingerspitze wird als Punkt auf der kalibrierten Projektionsflaeche interpretiert und kann dadurch mit der bestehenden ChArUco-Kalibrierung in Spielkoordinaten transformiert werden.

## Bestand im aktuellen System

Relevante bestehende Komponenten:

- `ProjectionInputController`
  - Steuert den Eingabezyklus.
  - Erfasst periodisch Kamerabilder.
  - Verwaltet Hold-Zeit, Cooldown und Button-Ausloesung.

- `ProjectionMarkerDetectionService`
  - Entzerrt aktuell das Kamerabild mit `CharucoCalibrationService.rectifyTable(...)`.
  - Sucht im entzerrten Bild nach ArUco-Markern.
  - Gibt die Marker-Mitte als UI-Koordinate zurueck.

- `CharucoCalibrationService`
  - Speichert und laedt die Projektionskalibrierung.
  - Entzerrt die Projektionsflaeche in ein rechteckiges Bild.

- `ProjectionButtonRegistry`
  - Prueft, ob eine UI-Koordinate innerhalb eines registrierten Projektionsbuttons liegt.

Der existierende Ablauf kann weitgehend erhalten bleiben. Ausgetauscht werden soll vor allem der Erkennungsservice.

## Zielarchitektur

Es soll ein neuer Service eingefuehrt werden, der aus einem Kamerabild eine Fingerposition auf der Projektionsflaeche bestimmt.

Vorgeschlagene Datenstruktur:

```kotlin
data class ProjectionTouchPosition(
    val x: Double,
    val y: Double,
    val confidence: Double
)
```

Die Koordinaten `x` und `y` liegen wie bisher im Koordinatensystem der Korge-UI:

- `x`: `0.0 .. UI.WINDOW_WIDTH`
- `y`: `0.0 .. UI.WINDOW_HEIGHT`

Der `ProjectionInputController` sollte perspektivisch nicht mehr speziell von `ProjectionMarkerPosition` abhaengen, sondern von einer allgemeinen Eingabeposition. Dadurch kann die bestehende Hold-/Cooldown-/Button-Logik unveraendert weiterverwendet werden.

## Modellansatz

Es soll ein vortrainiertes Hand-Erkennungsmodell verwendet werden. Bevorzugt wird ein ONNX-Modell mit Apache-2.0-Lizenz. Die Recherche ergibt aber eine wichtige Einschraenkung:

- Fachlich am passendsten ist der MediaPipe Hand Landmarker von Google. Er erkennt 21 Hand-Landmarks, gibt Landmarken in Bildkoordinaten und Weltkoordinaten aus und ist fuer Live-Video vorgesehen. Das MediaPipe-Repository steht unter Apache-2.0. Das offizielle aktuelle Modell wird aber als MediaPipe-Model-Bundle bereitgestellt, nicht als direktes ONNX-Modell.
- Als ONNX-nahe Alternative eignet sich `PINTO0309/PINTO_model_zoo`, insbesondere `033_Hand_Detection_and_Tracking`. Dieses Paket enthaelt eine MediaPipe-aehnliche Pipeline fuer Palm Detection und Hand Landmark Detection mit den 21 bekannten Handpunkten. Die Repository-Lizenz ist MIT, nicht Apache-2.0.

Entscheidung fuer die Umsetzung:

1. Primaere Empfehlung: MediaPipe-Hand-Landmark-Modell als fachliche Referenz verwenden und pruefen, ob die konkrete Modellvariante sauber nach ONNX konvertiert oder als ONNX-Version aus einer verlaesslichen Quelle eingebunden werden kann.
2. Praktische ONNX-Startoption: `PINTO0309/PINTO_model_zoo/033_Hand_Detection_and_Tracking` verwenden. Die MIT-Lizenz ist fuer dieses Projekt akzeptabel.
3. Keine eigene Modellanpassung im ersten Schritt. Erst messen, ob das Modell unter Beamerlicht, Kameraperspektive und Handgroessen ausreichend stabil ist.

Quellen fuer die Entscheidung:

- MediaPipe Hand Landmarker: https://developers.google.com/edge/mediapipe/solutions/vision/hand_landmarker
- MediaPipe Repository und Lizenz: https://github.com/google-ai-edge/mediapipe
- PINTO ONNX-Modell-Zoo: https://github.com/PINTO0309/PINTO_model_zoo/tree/main/033_Hand_Detection_and_Tracking

Minimal benoetigte Modellfaehigkeiten:

- Erkennung einer Hand im Kamerabild.
- Erkennung der Finger-Landmarks.
- Ausgabe der Zeigefinger-Fingerspitze.
- Ausreichende Confidence-Werte fuer Hand und Landmarken.

Wichtige Landmarken fuer die erste Version:

- Index finger tip.
- Index finger DIP/PIP/MCP zur Gestenvalidierung.
- Optional weitere Finger-Landmarks, um sicherzustellen, dass wirklich eine Zeigefinger-Geste vorliegt.

Eine eigene Modellanpassung oder ein Fine-Tuning sollte erst erfolgen, wenn der Prototyp zeigt, dass ein fertiges Modell unter den realen Licht- und Kamerabedingungen nicht stabil genug ist.

## Gestenerkennung

Die Eingabe soll nur akzeptiert werden, wenn die Geste plausibel einem ausgestreckten Zeigefinger entspricht.

Moegliche Kriterien:

- Zeigefinger-Landmarks bilden eine ausreichend gestreckte Linie.
- Abstand zwischen Zeigefinger-MCP, PIP, DIP und Tip ist plausibel.
- Fingerspitze liegt innerhalb oder nahe der kalibrierten Projektionsflaeche.
- Modell-Confidence liegt ueber einem konfigurierbaren Schwellwert.
- Die erkannte Position ist ueber mehrere Frames stabil genug.

Fuer die erste Version reicht eine konservative Gestenerkennung. Falsch-positive Eingaben sind problematischer als gelegentlich nicht erkannte Eingaben.

Konfigurierbare Startwerte:

```kotlin
const val PROJECTION_TOUCH_MIN_CONFIDENCE = 0.65
const val PROJECTION_TOUCH_SMOOTHING_FRAMES = 4
const val PROJECTION_TOUCH_MAX_FRAME_JUMP_PX = 80.0
```

Begruendung:

- `0.65` liegt bewusst ueber dem haeufigen Default-Wert `0.5`, weil falsche Button-Ausloesungen stoerender sind als ein nicht erkannter Frame.
- `4` Frames Glaettung reduzieren Zittern, ohne die Bedienung zu traege zu machen.
- `80px` maximaler Sprung zwischen akzeptierten Frames filtert grobe Fehldetektionen, erlaubt aber noch normale schnelle Fingerbewegungen.

Diese Werte sind Startwerte und muessen am echten Beamer validiert werden.

## Koordinatentransformation

Da die Fingerspitze die Projektionsflaeche beruehrt, kann sie als Punkt auf derselben Ebene wie die ChArUco-Kalibrierung behandelt werden.

Vorgeschlagener Ablauf:

1. Handmodell auf dem vollstaendigen Kamerabild ausfuehren.
2. Fingerspitze im Kamerabild bestimmen.
3. Pruefen, ob die Geste gueltig ist.
4. Fingerspitzenpunkt mit der vorhandenen ChArUco-Homographie auf die entzerrte Projektionsflaeche transformieren.
5. Entzerrte Koordinate auf `UI.WINDOW_WIDTH` und `UI.WINDOW_HEIGHT` skalieren.
6. Ergebnis an die bestehende Projektionsbutton-Logik uebergeben.

Wichtig: Das Modell sollte nicht nur auf dem bereits ausgeschnittenen/entzerrten Projektionsbild laufen. Die Hand kann am Rand teilweise ausserhalb liegen, waehrend die Fingerspitze noch auf der Projektionsflaeche ist. Deshalb sollte die Handerkennung auf dem originalen Kameraframe laufen; nur der finale Fingerspitzenpunkt wird transformiert.

## Arbeitspakete

### 1. Bestehenden Eingabeablauf abstrahieren

- Gemeinsame Datenstruktur fuer Projektions-Eingabepunkte einfuehren.
- `ProjectionInputController` so umbauen, dass er nicht mehr direkt an Marker-Erkennung gekoppelt ist.
- Bestehende ArUco-Erkennung als Fallback dauerhaft beibehalten.
- Umschaltlogik per Konstante vorsehen.

Vorgeschlagene Konstante:

```kotlin
enum class ProjectionInputMode {
    ARUCO,
    FINGER_TOUCH
}

val PROJECTION_INPUT_MODE = ProjectionInputMode.FINGER_TOUCH
```

Damit kann bewusst zwischen ArUco- und Finger-Erkennung gewechselt werden. ArUco bleibt im Code erhalten, wird aber nur verwendet, wenn `PROJECTION_INPUT_MODE` entsprechend gesetzt ist.

### 2. ONNX Runtime einbinden

- Passende JVM-Dependency pruefen und einbinden.
- Modell-Datei unter `resources` ablegen.
- Lade- und Initialisierungscode fuer das Modell erstellen.
- Fehlerfall definieren, wenn Modell nicht geladen werden kann.

### 3. Hand-Landmark-Erkennung prototypisch integrieren

- Kamera-Frame an Modell-Inputformat anpassen.
- Modell ausfuehren.
- Output in Landmark-Koordinaten uebersetzen.
- Confidence-Werte auswerten.
- Diagnosebilder und Rohdaten speichern, damit die Modellqualitaet am echten Beamer bewertet werden kann.
- In dieser Phase noch keine Buttons ausloesen.

Der erste Prototyp ist ein Diagnose-Tool, keine fertige Steuerung. Er soll zeigen, ob das Modell unter realen Bedingungen brauchbare Landmarken liefert.

Vorgeschlagener Ablauf des Prototyps:

1. Kamera-Frame erfassen.
2. Handmodell auf dem originalen Kamerabild ausfuehren.
3. Erkannte 21 Landmarks in Bildkoordinaten zurueckrechnen.
4. Zeigefinger-Fingerspitze markieren.
5. Geste "Zeigefinger ausgestreckt" grob bewerten.
6. Falls ChArUco-Kalibrierung vorhanden ist: Fingerspitze in UI-Koordinaten und reale `90 x 50 cm`-Koordinaten transformieren.
7. Debugbild und Textdatei mit Rohdaten speichern.

Vorgeschlagene Ausgabe:

```text
resources/finger-diagnostics/
  001-original.png
  001-landmarks.png
  001-result.txt
```

Auch fuer den Prototyp gilt: Das Ausgabeverzeichnis soll beim Start eines neuen Prototyp-Durchlaufs automatisch geleert werden. Dadurch bleiben die Diagnosebilder eindeutig einem aktuellen Testlauf zugeordnet und es sammeln sich nicht unkontrolliert alte Dateien an.

Vorgeschlagene Konstante fuer die maximale Anzahl gespeicherter Frames pro Prototyp-Durchlauf:

```kotlin
const val PROJECTION_TOUCH_PROTOTYPE_MAX_FRAMES = 100
```

Verhalten:

1. Wenn der Prototyp gestartet wird, wird `resources/finger-diagnostics/` geleert.
2. Danach werden pro erfasstem Prototyp-Frame Originalbild, Landmark-Debugbild und Rohdaten gespeichert.
3. Nach `PROJECTION_TOUCH_PROTOTYPE_MAX_FRAMES` werden keine weiteren Prototyp-Dateien geschrieben, bis der naechste Prototyp-Durchlauf gestartet wird.

Das Landmark-Debugbild soll enthalten:

- alle 21 Hand-Landmarks als Punkte,
- Verbindungslinien des Handskeletts,
- hervorgehobene Zeigefinger-Fingerspitze,
- erkannte Touch-Position in Kamerabildkoordinaten,
- transformierte Bildschirmkoordinate in UI-Pixeln,
- reale Koordinate auf der Projektionsflaeche in Zentimetern,
- Confidence,
- Gesture-State,
- Modellname oder Modellvariante,
- Verarbeitungszeit pro Frame.

Die Rohdaten-Datei soll mindestens enthalten:

```text
model=...
confidence=0.78
gestureValid=true
indexTipImageX=642.3
indexTipImageY=318.1
screenX=715.4
screenY=244.8
realXcm=59.6
realYcm=22.7
landmarks=[
  0: ...
  1: ...
  ...
  20: ...
]
```

Erst wenn diese gespeicherten Diagnosebilder zeigen, dass die Fingerspitze stabil und plausibel erkannt wird, soll die Integration in `ProjectionInputController` erfolgen.

### 4. Zeigefinger-Geste erkennen

- Gueltige Zeigefinger-Geste aus Landmarken ableiten.
- Mindest-Confidence und Plausibilitaetsregeln konfigurierbar machen.
- Frames ohne gueltige Geste als `null` behandeln.

### 5. Fingerspitze auf UI-Koordinaten abbilden

- Methode in `CharucoCalibrationService` ergaenzen, die einzelne Kamerabildpunkte per gespeicherter Homographie transformiert.
- Transformierte Koordinate auf UI-Groesse skalieren.
- Position nur akzeptieren, wenn sie innerhalb oder knapp neben der Projektionsflaeche liegt.

### 6. Debug- und Diagnosemodus bauen

- Debug-Bild mit erkannten Hand-Landmarks erzeugen.
- Fingerspitze markieren.
- Transformierte UI-Position anzeigen.
- Reale Position auf der Projektionsflaeche anzeigen.
- Gesture-State und Confidence loggen.
- Optional Vergleich mit ArUco-Erkennung ermoeglichen.

Der Debugmodus wird ueber eine Konstante in `Constants.kt` aktiviert:

```kotlin
const val PROJECTION_TOUCH_DEBUG_ENABLED = false
```

Wenn der Debugmodus aktiv ist, sollen Debugdateien gespeichert werden. Damit nicht tausende alte Dateien liegen bleiben, wird das Debug-Ausgabeverzeichnis beim Start eines neuen Debug-Durchlaufs automatisch geleert.

Vorgeschlagenes Ausgabeverzeichnis:

```text
resources/finger-diagnostics/
```

Vorgeschlagene Konstante fuer die maximale Anzahl gespeicherter Frames pro Debug-Durchlauf:

```kotlin
const val PROJECTION_TOUCH_DEBUG_MAX_FRAMES = 100
```

Verhalten:

1. Wenn `PROJECTION_TOUCH_DEBUG_ENABLED == true` und die Finger-Erkennung gestartet wird, wird `resources/finger-diagnostics/` geleert.
2. Danach werden pro erfasstem Debugframe Bild- und Textdateien gespeichert.
3. Nach `PROJECTION_TOUCH_DEBUG_MAX_FRAMES` werden keine weiteren Debugdateien mehr geschrieben, bis der naechste Debug-Durchlauf startet.

In das Debugbild soll gezeichnet werden:

- alle erkannten Hand-Landmarks,
- Verbindungslinien des Handskeletts,
- hervorgehobene Zeigefinger-Fingerspitze,
- erkannte Touch-Position in Kamerabildkoordinaten,
- transformierte Bildschirmkoordinate in UI-Pixeln,
- reale Koordinate auf der Projektionsflaeche in Zentimetern.

Die reale Flaeche wird als `90 x 50 cm` angenommen:

```kotlin
const val PROJECTION_TOUCH_SURFACE_WIDTH_CM = 90.0
const val PROJECTION_TOUCH_SURFACE_HEIGHT_CM = 50.0
```

Umrechnung aus UI-Koordinate:

```text
realXcm = touchX / UI.WINDOW_WIDTH * 90.0
realYcm = touchY / UI.WINDOW_HEIGHT * 50.0
```

Ein sichtbarer Cursor im Spiel wird nicht gebaut. Debug-Visualisierung erscheint nur im Debugbild, nicht als normales UI-Element auf der Projektionsflaeche.

### 7. Integration mit Button-Navigation

- Fingerposition in `ProjectionInputController` verwenden.
- Bestehende Hold-Zeit und Cooldown weiterverwenden.
- Hit-Buffer fuer Fingerbedienung neu abstimmen.
- Verhalten bei verlorener Erkennung testen.

### 8. Tests und manuelle Validierung

- Unit-Tests fuer Gestenlogik mit synthetischen Landmarken.
- Unit-Tests fuer Koordinatenskalierung.
- Manuelle Tests am Beamer:
  - Tippen auf jeden Button.
  - Finger am Rand der Projektionsflaeche.
  - Unterschiedliche Handgroessen.
  - Unterschiedliche Beleuchtung.
  - Kurzzeitiges Verdecken der Hand.

## Akzeptanzkriterien

- Ein ausgestreckter Zeigefinger auf der Projektionsflaeche wird als Eingabepunkt erkannt.
- Die erkannte Fingerspitze wird in korrekte UI-Koordinaten transformiert.
- Bestehende Projektionsbuttons koennen ohne ArUco-Marker ausgeloest werden.
- Nicht-gueltige Gesten loesen keine Buttons aus.
- Bei kurzfristigem Erkennungsverlust wird kein falscher Button ausgelost.
- Die ArUco-basierte Navigation bleibt als Fallback oder Vergleich verwendbar.
- Bei aktiviertem Debugmodus werden Landmarken, UI-Koordinaten und reale `90 x 50 cm`-Koordinaten im Debugbild angezeigt.
- Im normalen Spielbetrieb wird kein Finger-Cursor angezeigt.

## Risiken

- Das Modell erkennt Haende unter Beamerlicht oder Kameraperspektive unzuverlaessig.
- Die Fingerspitze wird erkannt, obwohl sie die Projektionsflaeche nicht beruehrt.
- Parallaxenfehler entstehen, wenn der Finger deutlich ueber der Flaeche schwebt.
- Die Latenz des Modells ist zu hoch fuer fluessige Bedienung.
- ONNX Runtime erhoeht die Plattform- und Packaging-Komplexitaet.

## Geklaerte Entscheidungen

- Modell: fachliche Referenz ist MediaPipe Hand Landmarker; praktische ONNX-Startoption ist `PINTO0309/PINTO_model_zoo/033_Hand_Detection_and_Tracking`. Die MIT-Lizenz ist akzeptabel. Ein sicher Apache-2.0-lizenziertes reines ONNX-Artefakt wurde nicht als bessere Option identifiziert.
- ArUco bleibt dauerhaft als Fallback erhalten.
- Debugmodus wird ueber `Constants.PROJECTION_TOUCH_DEBUG_ENABLED` aktiviert.
- Debugmodus speichert Dateien unter `resources/finger-diagnostics/`.
- Alte Debugdateien werden beim Start eines neuen Debug-Durchlaufs automatisch geloescht.
- Pro Debug-Durchlauf werden maximal `Constants.PROJECTION_TOUCH_DEBUG_MAX_FRAMES = 100` Frames gespeichert.
- Pro Prototyp-Durchlauf wird `resources/finger-diagnostics/` ebenfalls automatisch geleert.
- Pro Prototyp-Durchlauf werden maximal `Constants.PROJECTION_TOUCH_PROTOTYPE_MAX_FRAMES = 100` Frames gespeichert.
- Per `Constants.PROJECTION_INPUT_MODE` wird zwischen `ARUCO` und `FINGER_TOUCH` umgeschaltet.
- Mindest-Confidence startet mit `Constants.PROJECTION_TOUCH_MIN_CONFIDENCE = 0.65`.
- Positionsglaettung startet mit `Constants.PROJECTION_TOUCH_SMOOTHING_FRAMES = 4`.
- Grobe Fehldetektionen werden zusaetzlich mit `Constants.PROJECTION_TOUCH_MAX_FRAME_JUMP_PX = 80.0` begrenzt.
- Es wird kein sichtbarer Cursor im normalen Spielbetrieb angezeigt.

## Empfohlene Reihenfolge

1. Kleinen Prototyp fuer Hand-Landmarks auf Live-Kamerabild bauen.
2. Debug-Ausgabe fuer Fingerspitze und Confidence erstellen.
3. Gestenerkennung fuer ausgestreckten Zeigefinger implementieren.
4. Einzelpunkt-Transformation mit ChArUco-Homographie ergaenzen.
5. `ProjectionInputController` auf generische Eingabeposition umbauen.
6. Fingerposition an bestehende Button-Registry anschliessen.
7. Am echten Beamer abstimmen und Grenzfaelle dokumentieren.

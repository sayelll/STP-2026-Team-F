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

## Aktueller Implementierungsstand in diesem Branch

Diese Sektion beschreibt den Stand, der reproduziert werden soll, wenn diese Datei als Umsetzungsanweisung verwendet wird.

Die Finger-Touch-Erkennung ist in `service.ProjectionTouchDetectionService` umgesetzt. Der bestehende `ProjectionInputController` bleibt fuer Hold-Zeit, Cooldown und Button-Ausloesung verantwortlich und waehlt ueber `Constants.PROJECTION_INPUT_MODE` zwischen `ARUCO` und `FINGER_TOUCH`. Die gemeinsame Eingabestruktur ist:

```kotlin
data class ProjectionInputPosition(
    val x: Double,
    val y: Double,
    val confidence: Double = 1.0
)
```

Aktuelle Konstanten in `Constants.kt`:

```kotlin
val PROJECTION_INPUT_MODE = ProjectionInputMode.FINGER_TOUCH

const val PROJECTION_TOUCH_PALM_MODEL_PATH =
    "resources/models/hand/palm_detection_full_inf_post_192x192.onnx"
const val PROJECTION_TOUCH_LANDMARK_MODEL_PATH =
    "resources/models/hand/hand_landmark_sparse_Nx3x224x224.onnx"

const val PROJECTION_TOUCH_DEBUG_ENABLED = true
const val PROJECTION_TOUCH_DEBUG_MAX_FRAMES = 100
const val PROJECTION_TOUCH_PROTOTYPE_MAX_FRAMES = 100
const val PROJECTION_TOUCH_MIN_CONFIDENCE = 0.65
const val PROJECTION_TOUCH_SMOOTHING_FRAMES = 4
const val PROJECTION_TOUCH_MAX_FRAME_JUMP_PX = 80.0
const val PROJECTION_TOUCH_SURFACE_WIDTH_CM = 90.0
const val PROJECTION_TOUCH_SURFACE_HEIGHT_CM = 50.0
```

Wichtig: `PROJECTION_TOUCH_SMOOTHING_FRAMES` und `PROJECTION_TOUCH_MAX_FRAME_JUMP_PX` sind aktuell definiert, aber in der produktiven Finger-Touch-Pipeline noch nicht angewendet. Die aktuelle Pipeline akzeptiert oder verwirft jeweils das aktuelle Frame.

### Aktuelle Erkennungspipeline

1. `ProjectionTouchDetectionService.detectInputPosition(cameraImage)` ruft `detect(cameraImage)` auf, schreibt bei aktivem Debugmodus Diagnose-Dateien und gibt `result.inputPosition` zurueck.
2. `detect(cameraImage)` behandelt leere Bilder und faengt Fehler ab. Fehler liefern ein Result ohne Eingabeposition und mit lesbarem `reason`.
3. `detectInternal(...)` fuehrt zuerst die Palm Detection auf dem originalen Kamerabild aus.
4. Aus den Palm-Kandidaten werden maximal die zwei besten Kandidaten nach Score weiterverarbeitet.
5. Fuer jeden Kandidaten wird ein rotierter Hand-Crop aus dem originalen Kamerabild erzeugt.
6. Auf jedem Crop wird das Landmark-Modell ausgefuehrt.
7. Die Landmarken werden aus Crop-Koordinaten zurueck in originale Kamerabildkoordinaten transformiert.
8. Der beste Landmark-Kandidat wird anhand der kombinierten Confidence gewaehlt: `min(crop.palmScore, handScore)`.
9. Die Geste wird als ausgestreckter Zeigefinger validiert.
10. Bei gueltiger Geste wird Landmark `8` (`INDEX_TIP`) mit der ChArUco-Homographie nach Screen-/UI-Koordinaten transformiert.

### Palm Detection und Crop-Erzeugung

Das Palm-Modell erwartet `1 x 3 x 192 x 192`. Das Kamerabild wird mit Letterboxing skaliert, RGB-normalisiert und als CHW-Floatarray uebergeben.

Die Palm-Ausgabe wird in 8er-Bloecken gelesen:

```text
score, boxX, boxY, boxSize, kp0X, kp0Y, kp2X, kp2Y
```

Ein Palm-Kandidat wird nur akzeptiert, wenn:

```kotlin
score > Constants.PROJECTION_TOUCH_MIN_CONFIDENCE
boxSize > 0.0
```

Die aktuelle Berechnung ist:

```kotlin
val kp02X = kp2X - kp0X
val kp02Y = kp2Y - kp0Y
val size = 2.9 * boxSize
val rotation = normalizeRadians(0.5 * PI - atan2(-kp02Y, kp02X))
val centerX = boxX + 0.5 * boxSize * sin(rotation)
val centerY = (boxY - 0.5 * boxSize * cos(rotation)) * squareStandardSize
val normalizedCenterY = (centerY - squarePaddingHalfSize) / imageHeight
```

Der Palm-Kandidat wird danach in einen `HandRect` fuer das Kamerabild umgerechnet:

```kotlin
val whRatio = frameWidth.toDouble() / frameHeight.toDouble()
val xmin = ((centerX - size / 2.0) * frameWidth).coerceIn(0.0, frameWidth.toDouble())
val xmax = ((centerX + size / 2.0) * frameWidth).coerceIn(0.0, frameWidth.toDouble())
val ymin = ((centerY - size * whRatio / 2.0) * frameHeight).coerceIn(0.0, frameHeight.toDouble())
val ymax = ((centerY + size * whRatio / 2.0) * frameHeight).coerceIn(0.0, frameHeight.toDouble())
```

Der Crop wird nicht direkt aus dem Originalbild gedreht. Stattdessen wird zuerst ein schwarzes Padding-Bild mit doppelter Bilddiagonale erzeugt, damit beim Drehen keine Bildbereiche abgeschnitten werden. Das Originalbild wird mittig hineinkopiert. Danach wird um den gepaddeten Handmittelpunkt rotiert:

```kotlin
val rotationMatrix = getRotationMatrix2D(
    Point2f(paddedCenterX.toFloat(), paddedCenterY.toFloat()),
    rect.angleDegrees,
    1.0
)
warpAffine(padded, rotated, rotationMatrix, Size(diagonalSize, diagonalSize))
```

Aus dem rotierten Bild wird der Hand-Crop mit `rect.width` und `rect.height` ausgeschnitten.

### Landmark-Modell und kritische Ruecktransformation

Das Landmark-Modell erwartet `1 x 3 x 224 x 224`. Auch hier wird der Crop per Letterboxing skaliert und als normalisiertes RGB-CHW-Floatarray uebergeben.

Die Landmark-Ausgabe wird als 21 Punkte mit `x, y, z` interpretiert. Fuer die Touch-Erkennung werden nur `x` und `y` verwendet.

Die Rueckrechnung aus Modellkoordinate in Cropkoordinate entfernt zuerst das Letterboxing:

```kotlin
val normalizedX = xyz[base] / LANDMARK_INPUT_SIZE
val normalizedY = xyz[base + 1] / LANDMARK_INPUT_SIZE
val cropX = (normalizedX * LANDMARK_INPUT_SIZE - preprocessed.padX) /
    preprocessed.resizedWidth * crop.image.cols()
val cropY = (normalizedY * LANDMARK_INPUT_SIZE - preprocessed.padY) /
    preprocessed.resizedHeight * crop.image.rows()
```

Danach wird der Punkt aus dem rotierten, gepaddeten Bild zurueck ins originale Kamerabild transformiert. Der entscheidende Fine-Tuning-Fix ist das Vorzeichen der Rotation:

```kotlin
val angle = Math.toRadians(crop.angleDegrees)
```

Nicht verwenden:

```kotlin
val angle = Math.toRadians(-crop.angleDegrees)
```

Das negative Vorzeichen fuehrte in der Praxis dazu, dass die Position grob plausibel sein konnte, die Hand-/Fingerorientierung aber je nach Lage unterschiedlich falsch war. Mit positivem `crop.angleDegrees` werden die Landmarken passend zur zuvor per OpenCV rotierten Crop-Geometrie zurueckgerechnet.

Die Ruecktransformation lautet:

```kotlin
val rotatedX = crop.cropX + cropX
val rotatedY = crop.cropY + cropY
val dx = rotatedX - crop.paddedCenterX
val dy = rotatedY - crop.paddedCenterY
val paddedOriginalX = crop.paddedCenterX + cosA * dx - sinA * dy
val paddedOriginalY = crop.paddedCenterY + sinA * dx + cosA * dy

imageX = paddedOriginalX - crop.padX
imageY = paddedOriginalY - crop.padY
```

Dieser Vorzeichen-Fix ist einer der wichtigsten aktuellen Tuning-Schritte und soll bei einer Neuimplementierung exakt so uebernommen werden.

### Gestenvalidierung

Die aktuelle Gestenlogik akzeptiert nur einen plausibel ausgestreckten Zeigefinger. Verwendete Landmarken:

```text
0 = wrist
5 = index MCP
6 = index PIP
7 = index DIP
8 = index tip
```

Die Regeln sind:

```kotlin
val indexLength = distance(mcp, pip) + distance(pip, dip) + distance(dip, tip)
if (indexLength < 35.0) return false

val pipAngle = angleDegrees(mcp, pip, dip)
val dipAngle = angleDegrees(pip, dip, tip)
val tipBeyondPip = distance(wrist, tip) > distance(wrist, pip) * 1.15

return pipAngle > 140.0 && dipAngle > 140.0 && tipBeyondPip
```

### ChArUco-Transformation

Der finale Touch-Punkt ist aktuell Landmark `8`. Er wird als Kamerabildpunkt betrachtet und mit:

```kotlin
CharucoCalibrationService.transformCameraPointToScreen(indexTip.imageX, indexTip.imageY)
```

in UI-/Screenkoordinaten umgerechnet. Die ChArUco-Homographie wird also nur auf den finalen Punkt angewendet, nicht auf das gesamte Kamerabild fuer die Handerkennung.

### Debug- und Diagnoseausgabe

Bei aktivem Debugmodus werden die Dateien unter `resources/finger-diagnostics/` gespeichert:

```text
001-original.png
001-landmarks.png
001-result.txt
```

`startRun()` und `startPrototypeRun()` bereiten einen neuen Durchlauf vor. Wenn Debug aktiv ist, wird das Diagnoseverzeichnis dabei geleert. Danach werden maximal `maxDebugFrames` Frames geschrieben.

Das Debugbild enthaelt aktuell:

- Handskelett-Linien in Blau,
- alle Landmarkpunkte in Orange,
- `indexTip` / Landmark `8` als roten Punkt,
- Modellname,
- Confidence,
- `gestureValid`,
- `reason`,
- Screenkoordinate und reale Zentimeterkoordinate, falls vorhanden,
- `indexTipImage`,
- `processingMs`.

Die Textdatei enthaelt aktuell:

```text
model=PINTO hand detection and tracking ONNX
confidence=...
gestureValid=...
reason=...
processingMillis=...
indexTipImageX=...
indexTipImageY=...
screenX=...
screenY=...
realXcm=...
realYcm=...
landmarks=[
  0: (...)
  ...
  20: (...)
]
```

## Zielarchitektur

Es soll ein neuer Service eingefuehrt werden, der aus einem Kamerabild eine Fingerposition auf der Projektionsflaeche bestimmt.

Aktuelle Datenstruktur:

```kotlin
data class ProjectionInputPosition(
    val x: Double,
    val y: Double,
    val confidence: Double = 1.0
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

Aktuelle konfigurierbare Werte:

```kotlin
const val PROJECTION_TOUCH_MIN_CONFIDENCE = 0.65
const val PROJECTION_TOUCH_SMOOTHING_FRAMES = 4
const val PROJECTION_TOUCH_MAX_FRAME_JUMP_PX = 80.0
```

Begruendung:

- `0.65` liegt bewusst ueber dem haeufigen Default-Wert `0.5`, weil falsche Button-Ausloesungen stoerender sind als ein nicht erkannter Frame.
- `4` Frames Glaettung sind als Konstante vorgesehen, werden aktuell aber noch nicht angewendet.
- `80px` maximaler Sprung zwischen akzeptierten Frames ist als Konstante vorgesehen, wird aktuell aber noch nicht angewendet.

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
const val PROJECTION_TOUCH_DEBUG_ENABLED = true
```

Im aktuellen Branch ist der Debugmodus aktiv. Wenn der Debugmodus aktiv ist, werden Debugdateien gespeichert. Damit nicht tausende alte Dateien liegen bleiben, wird das Debug-Ausgabeverzeichnis beim Start eines neuen Debug-Durchlaufs automatisch geleert.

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
- `Constants.PROJECTION_TOUCH_SMOOTHING_FRAMES = 4` ist definiert, wird aktuell aber noch nicht in der produktiven Finger-Touch-Pipeline angewendet.
- `Constants.PROJECTION_TOUCH_MAX_FRAME_JUMP_PX = 80.0` ist definiert, wird aktuell aber noch nicht in der produktiven Finger-Touch-Pipeline angewendet.
- Der wichtigste aktuelle Fine-Tuning-Fix ist die positive Rueckrotierung in `mapLandmarksToCameraImage`: `Math.toRadians(crop.angleDegrees)`. Das negative Vorzeichen darf nicht wieder eingefuehrt werden.
- Es wird kein sichtbarer Cursor im normalen Spielbetrieb angezeigt.

## Empfohlene Reihenfolge

1. Kleinen Prototyp fuer Hand-Landmarks auf Live-Kamerabild bauen.
2. Debug-Ausgabe fuer Fingerspitze und Confidence erstellen.
3. Gestenerkennung fuer ausgestreckten Zeigefinger implementieren.
4. Einzelpunkt-Transformation mit ChArUco-Homographie ergaenzen.
5. `ProjectionInputController` auf generische Eingabeposition umbauen.
6. Fingerposition an bestehende Button-Registry anschliessen.
7. Am echten Beamer abstimmen und Grenzfaelle dokumentieren.

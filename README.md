# 麻雀 Riichi Calculator — Android (Kotlin + Jetpack Compose)

## Estructura del proyecto

```
MahjongCalculator/
├── build.gradle.kts                        ← build raíz
├── settings.gradle.kts
├── gradle/libs.versions.toml               ← version catalog
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/mahjong/calculator/
        │   ├── MainActivity.kt             ← entry point
        │   ├── MainViewModel.kt            ← estado + lógica de UI
        │   ├── model/
        │   │   ├── Tile.kt                 ← modelos de datos
        │   │   └── ScoringEngine.kt        ← motor de puntuación completo
        │   └── ui/
        │       ├── theme/Theme.kt          ← paleta, tipografía, MaterialTheme
        │       ├── components/
        │       │   ├── TileView.kt         ← ficha individual (efecto 3D marfil)
        │       │   ├── HandViewer.kt       ← tapete verde + tenpai box
        │       │   ├── TileKeyboard.kt     ← teclado de fichas
        │       │   └── Panels.kt           ← modo meld, settings, resultado
        │       └── screens/
        │           └── MainScreen.kt       ← pantalla principal
        └── res/
            └── values/
                ├── strings.xml
                └── themes.xml
```

## IntelliJ / Android Studio

Requisitos:
   - JDK 17+ (File → Project Structure → SDK)
   - Android SDK con `compileSdk 35`
   - Gradle 8.5+

## Funcionalidades implementadas

| Característica | Estado |
|---|---|
| Entrada de fichas con teclado visual | ✅ |
| Fichas con diseño 3D marfil | ✅ |
| Modos: Normal / Chi / Pon / Kan abierto / Kan cerrado | ✅ |
| Límite de mano dinámico (+1 por kan) | ✅ |
| Detección de Tenpai y esperas al llegar a 13 fichas | ✅ |
| Soporte 4 jugadores y 3 jugadores | ✅ |
| Configuración completa (vientos, doras, honbas, riichi…) | ✅ |
| Motor de puntuación: fu, han, yaku | ✅ |
| Todos los yakuman + double yakuman | ✅ |
| Kokushi Musou Juusan-men (doble yakuman) | ✅ |
| Suuankou Tanki (doble yakuman) | ✅ |
| Chuuren Poutou | ✅ |
| Tabla de pagos dealer/no-dealer tsumo/ron | ✅ |
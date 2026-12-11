# Caudal · gestor financiero móvil

App Android nativa (Kotlin + Jetpack Compose + Room) para repartir tu ingreso por categorías, registrar gastos y ahorrar en metas con una escalera 3D. Paquete: `pe.platadiaria`.

El diseño de referencia está en `Caudal_ Gestor financiero móvil/design_handoff_caudal_app/` (README + `Caudal App.dc.html`). Es solo referencia visual: la app lo recrea de forma nativa.

## Cómo abrirlo
1. Android Studio → **File › Open** → esta carpeta.
2. Espera el *Gradle Sync* y ejecuta en un celular o emulador (Android 8.0+, minSdk 26).
3. Pruebas: `./gradlew :app:testDebugUnitTest` · APK: `./gradlew :app:assembleDebug`.

## Qué hace
- **Onboarding (solo la primera vez):** *Tu ingreso* (frecuencia semanal/quincenal/mensual, monto, perfil) → *Reparte tu dinero* (monto por categoría y a qué metas irá el sobrante).
- **Inicio**, **Agregar** (teclado propio), **Movimientos**, **Calendario**.
- **Presupuesto** del periodo: cada gasto descuenta su categoría; si una se pasa, **Cubrir** con el sobrante de otra.
- **Cierre del periodo:** el ahorro (ingreso − gastado) se reparte entre una o varias metas. Si el ahorro es ≤ 0 la racha vuelve a cero.
- **Metas:** cada meta es una escalera 3D de 10 peldaños (1/10 de la meta cada uno), con avatar, monedas, confeti y vibración al desbloquear. Se pueden crear metas nuevas desde plantillas; la meta por defecto es "Fondo de emergencia".
- **Perfil:** nombre, frecuencia, ingreso por periodo, moneda y categorías son editables; recordatorio diario real (WorkManager, 20:00, solo si hoy no registraste movimientos) y "Dinero compartido" (preferencia, aún sin backend).

## Arquitectura
```
domain/   Modelos y reglas puras (Budget, Split, Streak, Stairs, PeriodMath, Money). Sin Android; con pruebas unitarias.
data/     Room (CaudalDatabase, Dao, Entities) + CaudalRepository (interfaz) + RoomCaudalRepository.
notify/   Reminders (WorkManager + notificación).
ui/       CaudalViewModel (único), CaudalApp (rutas + barra flotante), theme/ (tokens, vidrio), components/, screens/.
```
- La UI solo conoce la interfaz `CaudalRepository`: para conectar un backend se añade otra implementación sin tocar pantallas.
- Las rutas son un `enum Route` en el ViewModel; la barra inferior (Inicio, Calendario, +, Metas, Perfil) se oculta en onboarding y cierre.
- "Vidrio" = relleno translúcido + borde + brillo superior + sombra propia (`softShadow`) + manchas de color; Compose no tiene *backdrop blur*.
- `Stair3D` dibuja la escalera con proyección ortográfica propia en `Canvas` (equivalente a `rotateX(62°) rotateZ(ang)`), ordenando las caras por profundidad.
- Los iconos son Lucide: se parsean desde cadenas SVG (`Lucide.kt`).

## Datos
Todo es local (Room, `caudal.db`, versión 1; sin datos de ejemplo). Al cambiar el esquema hay que subir la versión y añadir una `Migration`; ahora mismo se usa migración destructiva porque aún no hay usuarios.

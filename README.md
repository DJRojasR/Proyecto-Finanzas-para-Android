# Plata Diaria · Beta 0.10 (diario + sobres)

App Android (Kotlin + Jetpack Compose). Hasta la 0.9 te decía **cuánto puedes gastar hoy**. Desde el pivote 2.0 (en curso) cambia de filosofía: **sin monto diario fijo**, repartes tu ingreso en "sobres" por categoría y lo que sobra o falta se arregla entre categorías, no día a día.

## Cómo abrirlo
1. Android Studio → **File › Open** → esta carpeta.
2. Espera el *Gradle Sync* y ejecuta en un celular o emulador (Android 8.0+).

> Desde la 0.6 los datos **se conservan** al actualizar. Cada cambio de tablas en `data/` necesita una `Migration` en `AppDatabase.kt` (ver `MIGRATION_2_3`).

## 🆕 0.10: "Hoy puedes gastar" + sobres, pronóstico y simulador
Siguiendo las recomendaciones de producto (la identidad de la app es **ayudarte a decidir cuánto puedes gastar**), Inicio vuelve a mostrar el monto del día, pero **sin quitar los sobres**: los dos conviven. En **Ajustes → Mostrar "Hoy puedes gastar"** se puede apagar para el modo "solo sobres" del 2.0.
- `domain/Forecast.kt`: `Forecast.dayStatus` (mensaje del día), `Forecast.simulate` ("¿Puedo comprarlo?"), `Forecast.project` (pronóstico hasta tu próxima plata con el promedio de gasto de los últimos 28 días, sin pagos fijos), `Insights.compute` (avisos inteligentes).
- `ui/screens/DailyCards.kt`: `DailyHeroCard`, `ForecastCard`, `InsightsCard`, `SimulatorSheet`.
- `Dashboard` ahora trae `spendableCents` y `targetDate`.
- Pruebas nuevas: `simuladorYPronostico`, `alertasInteligentes` (24 en total).

## 🧭 Rediseño 2.0: sobres por categoría
Reemplaza la promesa "hoy puedes gastar S/ X" por presupuesto por categoría ("sobres"), sin presión diaria. Qué ya existe en el código y qué falta:

**Ingreso y ahorro inicial** — ✅ hecho
- Al llegar la plata (mensual, semanal o quincenal, según `IncomeSource` / `ScheduleType`), el usuario la reparte entre sus categorías de gasto. Puede venir de trabajo, propina, mesada de los padres, cachuelo, etc. (`domain/Categories.kt`, `data/IncomeSource`, pantalla `IncomeSourcesScreen.kt`).
- El cuestionario pregunta "¿Cuánto tienes ahorrado ya?"; si es mayor a 0, crea la meta implícita "Ahorro general" y registra ese monto como ahorro inicial (`Questionnaire.kt`, `FinanzasViewModel.applyQuiz`).
- El cuestionario ya **no inventa** presupuestos: tiene un paso (`QType.BUDGET`) donde el usuario escribe cuánto quiere asignar a cada categoría de gasto, que siembra sus sobres del primer mes. (Antes `transportCents`/`lunchCents` adivinaban un monto por la opción elegida — se eliminó).

**Sobres por categoría (sin monto diario)** — ✅ hecho
- Cada categoría tiene un monto asignado al mes (`CategoryAllocation`, pestaña "Sobres" en Metas → `EnvelopesScreen.kt`).
- Si gastas menos en una categoría, ese sobrante **no se va solo** al ahorro o la meta: se queda disponible para cubrir otra categoría que se quede corta, moviéndolo a mano con "Cubrir con sobrante de otro sobre" (`EnvelopeAdjustment`, `vm.adjustEnvelope`). El dinero del ahorro/meta nunca se toca para tapar un hueco de categoría.
- Al cerrar el periodo (hoy: mes calendario) se ve el **neto total** de todos los sobres juntos (`Envelopes.monthNet`).
- `HomeScreen.kt` y las notificaciones (`notify/Notifications.kt`) ya no muestran "Hoy puedes gastar S/ X": muestran el estado de los sobres (cuánto queda disponible este mes, categorías ajustadas).
- **Por decidir:** ¿el cierre de periodo sigue siempre el mes calendario, o el propio ciclo de pago del usuario (semanal/quincenal)? Hoy el código solo cierra por mes calendario — sigue sin resolverse.

**Qué hacer con el sobrante al cerrar el periodo** — ✅ hecho
- Lo que sobra (o falta) en total se manda a Ahorro, a una Meta, o se divide, **según decida el usuario** en una hoja de cierre (`ui/screens/PeriodCloseSheet.kt`), con un switch para recordar esa elección (`SettingsState.surplusSplitPreference`) y no volver a preguntar. Ya no existe el envío automático fijo al "Fondo de emergencia".
- **A revisar:** si el usuario elige "dividir" sin una meta puntual, hoy cae a la meta creada más recientemente (o todo a Ahorro general si no tiene ninguna) — es una heurística, no algo que se haya pedido explícitamente; y el sheet reaparece cada vez que se abre la app hasta que el usuario resuelve el cierre pendiente (no tiene "recuérdamelo después").

**Meta con avatar en escalera** — ✅ hecho
- Cada Meta muestra un avatar (`ui/GoalStairsAvatar.kt`) que sube los escalones según el % ahorrado, con hitos en 25/50/75/100 % y confeti al completarla.

**Racha tipo Duolingo** — ✅ hecho
- Si el periodo cierra en positivo, la racha sube. Si cierra en negativo, se gasta un "congelamiento" si hay disponible (la racha no se rompe); sin congelamientos, ahí sí se resetea a 0. Se gana 1 congelamiento nuevo cada 3 periodos positivos seguidos (tope 2) — regla definida durante la implementación, a confirmar con el dueño del proyecto si es la que quiere.

## Al entrar: cuestionario interactivo (0.9)
`ui/screens/QuizScreen.kt` + preguntas en `domain/Questionnaire.kt`. Casi todo con botones; cada perfil tiene sus preguntas:
- **Estudiante**: de dónde sale tu plata, cada cuánto y cuánto, días de clase, cómo vas, dónde almuerzas, en qué gastas, para qué ahorrar.
- **Trabajador**: cada cuánto y cuánto te pagan, grati/CTS, días de trabajo, transporte, almuerzo, pagos fijos, tarjeta de crédito, ahorros.
- **Independiente**: cómo ganas, si tus ingresos son parejos, cuánto en un mes normal, dónde trabajas, almuerzo, gastos, colchón.
Al final muestra un resumen y configura: calendario, plan diario, meta, fondo de emergencia, tarjeta, orden de categorías. Se puede rehacer en Ajustes.

## (Antes) bienvenida en pasos cortos
1. **¿Cómo te llamas?** (se usa en el saludo; se cambia en Ajustes)
2. **¿Cómo recibes tu dinero?**
3. Solo si tiene sueldo fijo: **¿cuánto recibes y cuándo te pagan?** (opcional). El día de pago, Inicio muestra una tarjeta para registrar el sueldo con un toque.

| Perfil | Categorías que ve | Calendario por defecto |
|---|---|---|
| 🎓 Estudio y recibo propina | Transporte, Comida, Delivery, Estudios… / Padres, Familia, Cachuelo, Propina | "No sé" (fin de mes); puede elegir semanal, mensual o fecha |
| 💼 Tengo sueldo fijo | Transporte, Comida, Alquiler, Servicios, Salud… / Sueldo, Bonos | Quincenal (15 y fin de mes) |
| 🧑‍💻 Trabajo independiente | Transporte, Comida, Trabajo, Alquiler… / Clientes, Cachuelo, Ventas | Irregular; puede poner fecha exacta |

Todo lo que cambia por perfil está en `domain/Profiles.kt`.
Los saldos y la fecha de pago se piden **después**, desde la tarjeta "Primeros pasos" en Inicio.

## Pantallas
- **Inicio**: tarjeta oscura con "Hoy puedes gastar", billeteras (Efectivo, Yape, Plin, Banco), cuadrícula de gastos, chips de ingresos y últimos movimientos.
- **Registro por pasos** (`ui/screens/QuickAddSheet.kt`), gastos e ingresos separados:
  - Desde una categoría (ej. Transporte) → directo al monto, sin otras opciones.
  - Desde el botón **+** → ¿Gasto o ingreso? → solo categorías de ese tipo → monto.
  - Cada paso entra deslizándose; el ícono hace "pop" y el monto salta con cada tecla.
- **Movimientos**: por mes, con entradas y salidas, filtros y agrupado por día. Toca uno para editarlo o eliminarlo.
- **Análisis**: semana o mes, gráfico de dona por categoría, gasto por día y frases sobre tus hábitos.
- **Gastos | Ingresos**: un solo bloque en Inicio con un botón para alternar (animado). Muestra lo del mes; si una categoría tiene presupuesto, aparece una barrita.
- **Billeteras** (`ui/screens/AccountsScreen.kt`, catálogo en `domain/AccountCatalog.kt`): bancos y cajas de Perú, billeteras digitales, propias con nombre libre y **tarjetas de crédito** (deuda, línea y día de pago). Compras con tarjeta cuentan como gasto; la deuda se descuenta de lo que tienes; se paga con "Mover" desde el banco. Inicio avisa unos días antes del pago.
- **Presupuesto mensual** (Análisis): límite por categoría, avisos al 80 % y al pasarte.
- **Gratificación y CTS** (sueldo fijo): en julio/diciembre y mayo/noviembre aparece un aviso para registrarla y repartirla (fondo de emergencia, una meta, para ti).
- **Fondo de emergencia** (opcional): meta recomendada de 3 o 6 meses de gastos.
- **Mi plan de gastos** (`ui/screens/PlanScreen.kt`, lógica en `domain/SpendingPlan.kt`): el usuario dice cuánto gasta en cada categoría y cada cuánto (al día con días por semana, a la semana, al mes). Calcula el total del mes, lo compara con lo que recibe y puede usarse como presupuesto. En Inicio aparece "Tu plan de hoy".
- **Notificaciones** (`notify/Notifications.kt`, WorkManager): mañana ("Hoy puedes gastar S/ X" + plan de hoy), pagos fijos y tarjetas que vencen hoy/mañana, gratificación/CTS, y en la noche un recordatorio o el resumen frente a tu plan. Horas y switches en Ajustes; botón "Probar ahora".
- **Pagos fijos** (pestaña en Metas, `ui/screens/RecurringScreen.kt`): alquiler, pensión, Netflix… o deudas **en cuotas** que se terminan solas. Se apartan automáticamente del "Hoy puedes gastar"; los que vencen en ≤3 días aparecen en Inicio con botón **Pagar** (pagarlos no cuenta como "te pasaste").
- **Mover plata** (botón en Billeteras o en +): de Banco a Efectivo, a Yape… No cuenta como gasto ni ingreso.
- **Fecha**: al registrar se elige Hoy, Ayer u Otra fecha.
- **Metas**: varias metas de ahorro, cada una con su progreso, aportes, retiros y "cuánto guardar por semana". También está la pestaña **Deudas**.
- **Próximamente** (💡 arriba): lo que viene después, incluida la versión 2 para sueldo fijo, y tus ideas.
- **Ajustes** (⚙️): cambiar perfil, calendario de pago, saldos y pagos fijos.

## Animaciones (0.3)
- **Splash + intro** (`ui/Intro.kt`): moneda que gira y rebota, brillos y el nombre. Se salta tocando.
- **Movimiento** (`ui/Motion.kt`): `entrance()` para entradas escalonadas, `pressScale()` para el rebote al tocar, `AnimatedAmountText` para montos que cuentan.
- **Confeti** (`ui/Confetti.kt`): al completar una meta.
- **Aviso flotante**: al guardar, con vibración suave (en `ui/PlataApp.kt`).

## El cálculo
```
límite de hoy = (dinero al empezar el día − pagos fijos pendientes) ÷ días hasta tu próxima plata
te queda hoy  = límite de hoy − lo que ya gastaste hoy
```

## Estructura
```
app/src/main/java/pe/platadiaria/
├── data/     Room (movimientos, saldos, metas, deudas) + ajustes
├── domain/   Profiles, Categories, QuickParser, Calculator, Money  (sin Android: se puede probar)
└── ui/       Tema, componentes, Styles (íconos/colores), pantallas
app/src/test/ Pruebas (clic derecho › Run)
```

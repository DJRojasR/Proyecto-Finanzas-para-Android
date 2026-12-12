# Próximamente

> Esta lista también está dentro de la app (💡 en Inicio).
> Si agregas algo aquí, agrégalo también en `ui/screens/RoadmapScreen.kt`.

## ✅ Listo en 0.2
- [x] Elegir tipo de persona al entrar (estudiante, sueldo fijo, independiente)
- [x] Categorías y textos según el perfil
- [x] Calendario de pago: semanal, quincenal, mensual o fecha exacta
- [x] Varias metas de ahorro con aportes y retiros
- [x] Editar y eliminar movimientos
- [x] Análisis semanal y mensual con gráfico de dona
- [x] Nuevo diseño (morado/azul noche, barra flotante, teclado numérico)

## ✅ Listo en 0.3
- [x] Splash del sistema + intro animada (moneda que gira)
- [x] Tarjetas que entran escalonadas, montos que cuentan, barras que se llenan
- [x] Botones con rebote, transición suave entre pantallas
- [x] Aviso flotante + vibración al guardar ("te quedan S/ X hoy")
- [x] Confeti al completar una meta

## ✅ Listo en 0.4
- [x] Registro por pasos con gastos e ingresos separados (animado)
- [x] Se quitó "Escríbelo rápido" de Inicio (el lector de texto sigue en domain/QuickParser.kt para la futura versión con voz/IA)

## ✅ Listo en 0.5
- [x] Nombre del usuario en la bienvenida y en Ajustes
- [x] Sueldo: monto + día de pago; tarjeta "¡Hoy es día de pago!" para registrarlo con un toque
- [x] "¿Recibiste plata?" más grande y en bloque verde

## ✅ Listo en 0.6
- [x] Pagos fijos mensuales y deudas en cuotas (botón Pagar, aviso en Inicio)
- [x] Mover plata entre billeteras
- [x] Fecha del movimiento: hoy / ayer / otra
- [x] Migración de base de datos sin borrar datos

## ✅ Listo en 0.7
- [x] Botón Gastos | Ingresos animado
- [x] Bancos y billeteras de Perú + propias; tarjetas de crédito con deuda y día de pago
- [x] Presupuesto mensual por categoría (avisos al 80 % y al pasarte)
- [x] Gratificación y CTS: aviso, registro y reparto
- [x] Fondo de emergencia opcional (3 o 6 meses de gastos)

## ✅ Listo en 0.8
- [x] Mi plan de gastos (al día / semana / mes) + "Tu plan de hoy"
- [x] Notificaciones: mañana, noche, pagos por vencer, gratificación/CTS
- [x] Categoría Viajes

## ✅ Listo en 0.9
- [x] Cuestionario interactivo por perfil que arma la app; se rehace desde Ajustes
- [x] Encabezado de Inicio más limpio

## 🔄 Pivote 2.0: sobres sin monto diario (en curso)
Idea nueva: dejar de decir "hoy puedes gastar S/ X" y en su lugar repartir el ingreso en sobres por categoría; el sobrante de una categoría tapa el hueco de otra (nunca se usa el ahorro/meta para eso); al cerrar el periodo se ve el sobrante total y el usuario decide a dónde va. Ver detalle y estado real del código en el README, sección "Rediseño 2.0".
- [x] Sobres por categoría y mes (`domain/Envelopes.kt`, `CategoryAllocation`)
- [x] Cubrir un sobre en rojo con el sobrante de otro, a mano (`EnvelopeAdjustment`, `EnvelopesScreen.kt`)
- [x] Fuentes de ingreso diferenciadas, con su propia frecuencia (`IncomeSource`, `IncomeSourcesScreen.kt`)
- [x] Racha de meses y registro de cierre de mes (`MonthClose`, `currentStreak`)
- [x] Onboarding: registrar también el ahorro que ya tienes (pregunta "¿cuánto tienes ahorrado ya?" → meta implícita "Ahorro general")
- [x] Quitar los montos predeterminados del cuestionario — reemplazado por un paso (`QType.BUDGET`) donde el usuario escribe el monto que asigna a cada categoría
- [x] Quitar "Hoy puedes gastar S/ X" de Inicio y de las notificaciones; ahora muestran el estado de los sobres
- [x] Al cerrar el periodo, preguntar a dónde va el sobrante/déficit (Ahorro / una Meta / dividir) en vez de mandarlo automático a un "Fondo de emergencia" fijo (`PeriodCloseSheet.kt`)
- [x] Guardar una preferencia de reparto por defecto para no preguntar cada vez (`surplusSplitPreference`)
- [x] Avatar que sube una escalera según el % ahorrado de cada Meta (`ui/GoalStairsAvatar.kt`)
- [x] Racha con "congelamiento" (como Duolingo): cada 3 periodos seguidos en positivo se gana 1 congelamiento (tope 2); se gasta uno antes de resetear la racha a 0
- [ ] Decidir si el cierre de periodo sigue el mes calendario o el ciclo de pago del usuario (semanal/quincenal) — sigue sin resolver, hoy el cierre siempre es por mes calendario
- [x] Arreglar el test `cuestionario()` de `QuickParserTest.kt` (ahora espera presupuestos vacíos si el usuario no los escribe)
- [x] Arreglar cierre de la app al abrir: `checkMonthClose()` se llamaba antes de crear los StateFlow (NullPointerException)
- [ ] Revisar y confirmar reglas inventadas durante la implementación (el dueño no las había definido exactas):
  - Regla de congelamientos: "cada 3 meses positivos seguidos = +1, tope 2"
  - Qué pasa al elegir "dividir" sin una meta específica (hoy cae a la meta más reciente creada, o todo a Ahorro general si no hay ninguna)
  - La meta "Ahorro general" nace con `targetCents` igual al monto inicial (o sea, "al 100%") — revisar si se prefiere otro criterio
- [ ] Enlace "Ver todos tus sobres" en Inicio abre Metas pero no necesariamente la pestaña "Sobres" exacta (falta un `openEnvelopes` en `Nav`, similar a `openPayments`)
- [ ] El sheet de cierre de periodo pendiente no tiene "recuérdamelo después": si se cierra sin elegir, vuelve a aparecer la próxima vez que se abra la app

## ✅ Listo en 0.10 (recomendaciones: "decidir cuánto puedes gastar")
Vuelve "Hoy puedes gastar" a Inicio **junto con** los sobres del 2.0; se puede apagar en Ajustes (modo solo sobres).
- [x] Inicio claro estilo "safe to spend": monto grande, mensaje según cómo vas (Genial / Vas bien / Cuidado / Te pasaste), gastado hoy, Tienes · Apartado · Próxima plata (`ui/screens/DailyCards.kt`)
- [x] Simulador "¿Puedo comprarlo?" (`Forecast.simulate`): hoy antes/después y cuánto quedaría por día desde mañana
- [x] Pronóstico hasta tu próxima plata según tu ritmo de los últimos 28 días; fecha en que te quedarías sin plata (`Forecast.project`)
- [x] Avisos inteligentes (`Insights`): categoría por encima de lo normal, mes vs mes pasado, ahorro del mes
- [x] El aviso de la mañana vuelve a decir "Hoy puedes gastar" + pronóstico en rojo + alerta
- [x] Interruptor `showDaily` en Ajustes
- [x] Campanita 🔔 al lado de Ajustes: panel de avisos (pagos, tarjetas, sobres en rojo, pronóstico, sueldo, grati/CTS, avisos inteligentes) con globito rojo y acceso a configurar notificaciones (`ui/screens/AlertsSheet.kt`)
- [ ] Siguiente: seguridad (PIN/huella), copia de seguridad/exportar, retos y logros, calendario financiero, escanear boletas

## ✅ Listo en 0.11
- [x] Billeteras personalizables: color (16) e ícono (16) a elección, con vista previa; "Usar el original" para volver al del catálogo (`Account.colorArgb`, `Account.iconKey`, `MIGRATION_6_7`)
- [x] Usuarios nuevos empiezan solo con Efectivo + Cuenta bancaria (`AccountIds.starter`); Yape/Plin quedan en el catálogo
- [x] La migración 6→7 quita Yape/Plin solo si nunca se usaron (saldo 0, sin movimientos ni pagos fijos)
- [x] "Crea la tuya" primero al agregar billetera (sirve para cualquier banco o app de cualquier país)

## ✅ Listo en 0.12 (P0 seguros del análisis de producto)
- [x] Exportar movimientos a CSV con BOM UTF-8 (`domain/CsvExport.kt`, Ajustes → Tus datos). Respaldo: copia de seguridad de Android (`allowBackup`)
- [x] "Deshacer" en el aviso flotante tras guardar (`movementDao().deleteByIds`, `vm.undoable`)
- [x] Cierre de mes con "Decidir después": se pospone 1 día y queda en la campanita (`closeSnoozedUntil`)
- [x] Intro animada solo la primera vez (`introSeen`)
- [x] Contraste AA: TextoSuave #62627A, Verde #15803D, Rojo #D02F3A
- [ ] Pendiente de decidir con el equipo: sobres a modo avanzado, fusionar Presupuesto + Sobres, quitar fuentes de ingreso, Inicio de 4 bloques, racha de días, cuestionario de 4 preguntas

## ⭐ Versión 2: más para quien tiene sueldo fijo
- [ ] Compras en cuotas con tarjeta
- [ ] Fecha de cierre de la tarjeta (estado de cuenta)
- [ ] Límite total del mes

## Mejoras para todos
- [ ] Registro por voz
- [ ] Recordatorios de cobro de deudas
- [ ] Retos (una semana sin delivery…)
- [ ] Calendario financiero
- [ ] Exportar a Excel / PDF
- [ ] Registro con IA
- [ ] Modo oscuro
- [ ] Racha de días registrando 🔥
- [ ] Logros e insignias
- [ ] Widget en la pantalla del celular

## Futuro
- [ ] Cuentas compartidas (familia / pareja)
- [ ] Respaldo en la nube
- [ ] Sincronización bancaria

## Cómo saber si la beta funciona
¿El usuario registra algo **al menos 4 días por semana** después de un mes?

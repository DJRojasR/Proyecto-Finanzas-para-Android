# Caudal — Cambios de flujo a implementar

Este documento describe todos los cambios hechos al diseño de Caudal App (archivo de referencia: `Caudal App.dc.html`, que acompaña a este documento). El proyecto actual está en la versión **anterior** a estos cambios. Implementa cada punto adaptándolo a la arquitectura, estilos y convenciones que ya tiene el proyecto. Si algo choca con el código existente, pregunta antes de reescribir.

Moneda por defecto: S/. Todo el texto de la interfaz va en español.

---

## 0. Modelo de datos (resumen)

### Categoría del reparto (`envelope`)
| Campo | Tipo | Uso |
|---|---|---|
| `id` | string | id de catálogo (`comida`, `telefono`…) o generado (`nueva3`) para nombres propios |
| `name` | string | nombre visible |
| `assigned` | number | monto asignado este periodo |
| `spent` | number | gastado este periodo |
| `color` | string | color único (primer color libre de la paleta) |
| `fixed` | bool | pago fijo |
| `payDay` | number | día de pago del fijo (1, 5, 10, 15, 20, 25, 28) |
| `paid` | bool | fijo ya pagado este periodo |
| `hist` | number[] | últimos 3 montos pagados del fijo |
| `cov` | number | monto cubierto desde el total este periodo (se revierte al empezar nuevo periodo) |

### Estado general nuevo
- `freq`: `semanal` · `quincenal` · `mensual` · **`varia`** (nuevo)
- `income`: monto a repartir
- `hasSav` (bool) y `savings` (number): ahorro previo
- `moved`: neto pasado del total a metas (sube al pasar, baja al retirar)
- `carry`: sobrantes acumulados de periodos cerrados
- `spentT`: gastado "Del total"
- `pctMode` (bool): reparto en %
- Ajustes de acceso rápido: `qaNotif`, `notif` (recordatorio), `qaHour`, `qaMode` (`auto`/`manual`), `qaPick` (2 ids)

### Fórmula del total de Inicio
```
base      = Σ (assigned − cov)          // reparto sin lo cubierto desde el total
cubierto  = Σ cov
total = max(0, income − base)            // lo que no se asignó
      + (hasSav ? savings : 0)           // ahorro previo
      + ingresos nuevos registrados que NO se repartieron
      + carry                            // sobrantes de periodos cerrados
      − moved                            // neto enviado a metas
      − cubierto                         // usado para cubrir categorías
      − spentT                           // gastos "Del total"
```
El total es el **ahorro hormiga**: por defecto no se gasta, solo crece.

---

## 1. Configuración inicial

### 1.1 Pantalla 01 "Tu ingreso"
- Frecuencia: agregar opción **"Varía"** (descripción: "No es fijo · repartes cada vez que entra").
- Cambiar pregunta a **"¿Cuánto tienes para repartir ahora?"** con subtítulo "Lo que recibes o lo que tienes hoy. Cada persona es distinta."
- **Quitar** los botones de montos fijos (500/700/1000/1500). Solo campo libre.
- Nueva tarjeta **"¿Ya tienes algo ahorrado?"** con No/Sí. Si Sí → campo de monto. Texto de ayuda:
  - Sí: "Este dinero no se reparte en categorías: va directo a tu total en Inicio."
  - No: "No pasa nada: empiezas con lo que te sobre al repartir."
- "¿Qué te describe mejor?" sigue igual (define categorías sugeridas por perfil).

### 1.2 Pantalla 02 "Reparte tu dinero"
- **Nueva categoría** ya no agrega una al azar: abre un panel inferior ("Nueva categoría · Elige una o crea la tuya") con:
  - Campo de nombre propio (máx. 20) + botón "Crear" (también Enter).
  - Chips de sugeridas (catálogo: Ocio, Salud, Ropa, Regalos, Mascota, Vivienda, Comida, Movilidad, Servicios, Teléfono, Gym, Estudio, Personal, Herramientas, Impuestos, Box). Ocultar las ya agregadas. Si no queda ninguna: "Ya agregaste todas las sugeridas. Crea una con tu propio nombre."
- Cada fila: botón **papelera** para eliminar (no se puede borrar la última). Al borrar aparece barra **"Eliminaste X · Deshacer"** por 5 s que la restaura en su posición.
- Cada fila: botón **"Fijo"**. Al activarlo aparece botón **"día 15"** que rota entre 1, 5, 10, 15, 20, 25, 28. Texto: "· estimado".
- Selector **S/ | %** arriba de la lista:
  - En %: − / + cambian 5% del ingreso; el monto muestra el %, y debajo el monto en soles.
  - Si cambia el ingreso estando en %, las categorías **no fijas** se reescalan proporcionalmente. **Los fijos se quedan en soles** (muestran "fijo en soles", − / + de S/ 1 en S/ 1).
- **Quitar** la sección "El sobrante se reparte entre (elige una o más)". El texto bajo la barra dice: "Lo que no asignes va a tu total de Inicio. Desde Balance decides cuánto pasar a tus metas."

---

## 2. Inicio (pantalla 03)

### 2.1 Total de dinero
- Usar la fórmula de la sección 0. Debajo, nota de origen: "Sobrante de tu reparto" + " + ahorro previo" + " + ingresos" + " + sobrantes de periodos" según aplique.

### 2.2 Balance (metas)
- Línea: "Disponible para repartir: **S/ X** · + para pasar, − para retirar".
- Cada meta tiene **−** (retirar) y **+** (pasar). Ambos abren panel inferior:
  - Título "Pasar a {meta}" / "Retirar de {meta}". Subtítulo "Disponible en tu total: S/ X" / "En esta meta: S/ Y".
  - Campo de monto + chips S/ 20, S/ 50, S/ 100, Todo.
  - Si supera el máximo: "Máximo S/ X" en rojo y botón deshabilitado.
  - Retirar muestra: "Úsalo en una emergencia: vuelve a tu total de Inicio."
  - Botones: "Pasar a la meta" / "Retirar a mi total".

### 2.3 Pagos fijos por confirmar (tarjeta nueva)
- Lista los fijos con `paid = false`: "Teléfono · Vence el 15 · estimado S/ 50" + botón **"Ya pagué"**.
- "Ya pagué" abre panel: "¿Cuánto pagaste de Teléfono?" con el estimado ya escrito.
  - Igual: "Igual a lo estimado."
  - Menor: "Te sobran S/ 2: se suman al sobrante de Teléfono."
  - Mayor (rojo): "Son S/ 2 más: podrás cubrirlos con otra categoría en Presupuesto."
  - Confirmar → `spent = monto real`, `paid = true`, guardar en `hist` (últimos 3) y registrar movimiento "Teléfono (fijo)".
  - Si los últimos 3 pagos son iguales y distintos de lo asignado → segundo paso: **"¿Subimos Teléfono a S/ 52?"** con "Sí, ajustar" / "Dejarlo igual".

### 2.4 Avisos al 80% (tarjeta nueva)
- "⚠ Ojo con estas categorías": categorías no fijas con `spent/assigned ≥ 0.8`.
  - ≥ 100%: "Te pasaste por S/ X" (rojo).
  - 80–99%: "Usaste el N% · quedan D días" (días restantes del periodo actual).

### 2.5 Distribución (círculo)
- **Quitar** las pestañas Semanal/Quincenal/Mensual. Usa la frecuencia de la configuración ("Este mes · según tu reparto"; "Varía" = últimos 30 días).
- El círculo se divide en las **categorías del reparto**, cada porción proporcional a `assigned`.
  - Fondo de cada porción: su color a baja opacidad. Relleno: proporción `spent/assigned`. Si se pasó → rojo.
  - Fijo no pagado: anillo delgado = **"reservado"**.
- Encabezado: "S/ gastado · de S/ repartido".
- Centro: por defecto "Gastado S/ X de S/ Y". Mantener presionada una porción → "{Categoría} S/ gastado · de S/ asignado" (o "reservado · vence el N", o "· te pasaste").
- Leyenda: nombre + "N% usado" o "reservado".

---

## 3. Presupuesto del periodo (pantalla 04)
- Botón **"✎ Editar reparto"** bajo el título → lleva a la pantalla 11.
- Panel **Cubrir**: subtítulo "Primero usa lo que sobra en otra categoría. Si no alcanza, toma de tu total." Después de las categorías con sobrante, fila **"Tu total"** ("En tu total: S/ X" + "Usar S/ Y"). Al usarla: `assigned += monto` y `cov += monto` en la categoría.

## 4. Editar reparto (pantalla 11, nueva)
- Mismo contenido que el paso 2 de la configuración (barra, selector S/ | %, filas con − / +, Fijo, día, papelera, Nueva categoría, Deshacer), sin la barra de progreso ni destinos.
- Título "Editar reparto", subtítulo "Agrega, quita o cambia montos cuando quieras." Botón "Guardar cambios".
- Comparte los mismos datos que la configuración.

## 5. Agregar movimiento (pantalla 05)
- **Gasto**: la grilla muestra las **categorías del reparto**, cada una con "S/ X libre" (rojo si se pasó). Ordenadas por uso (más usadas primero). Guardar un gasto suma a `spent` de esa categoría.
- **Ingreso**: categorías de ingreso (Salario, Freelance, Ventas, Regalo, Inversión, Otros), ordenadas por uso.
- Cuadro **"+ Nueva"** → panel "Nueva categoría de gasto/ingreso" con nombre propio + sugeridas:
  - Gasto: catálogo de la 1.2; se agrega al reparto con S/ 0 (aviso: "asígnale monto en Editar reparto").
  - Ingreso: Propinas, Bono, Alquiler, Beca, Préstamo devuelto, Reembolso.
- Cuadro con candado **"Del total · fechas especiales"** (solo en Gasto) → panel de confirmación: "¿Usar dinero de tu total? Tu total es tu ahorro hormiga: crece con lo que te sobra. Úsalo solo en fechas especiales, como un cumpleaños o una fiesta. Tienes S/ X en tu total." Botones "Sí, es una fecha especial" / "Mejor no". El gasto suma a `spentT` y en Movimientos sale como "Del total".
- Si `freq = varia` y se guarda un **ingreso** → panel "¿Repartes estos S/ X?":
  - "Repartir ahora": `income += monto`, marca el movimiento como repartido (no suma directo al total) y lleva a Editar reparto.
  - "Dejar en mi total": suma al total.

## 6. Cierre del periodo (pantalla 08)
- Renombrar a "Cierre del periodo". **Quitar** "Reparte tu sobrante" (reparto a metas).
- Tarjeta "Tu sobrante va a tu total": "Lo que sobró en tus categorías (S/ X) se suma a tu total de Inicio. Los pagos fijos pendientes quedan reservados. Después, desde Balance, decides cuánto pasar al fondo de emergencia o a tus metas."
  - Sobrante = Σ (assigned − spent) excluyendo fijos no pagados.
- Botón "Pasar S/ X a mi total" → `carry += sobrante`, cierra el periodo, actualiza racha.
- Resultado: "Pasaste S/ X a tu total. Ve a Balance en Inicio para moverlo a tus metas cuando quieras."
- Botón **"Empezar nuevo periodo"**: `carry += lo no asignado`, cada categoría `spent = 0`, `assigned −= cov`, `cov = 0`, fijos `paid = false`. Las metas **no** se tocan.

## 7. Acceso rápido

### 7.1 Widget (pantalla 12)
- Widget "Caudal · Gasto rápido" con el total y las 4 categorías no fijas más usadas ("S/ X libre").
- Tocar categoría → panel con monto + chips S/ 5, 10, 20 → "Guardar gasto". Registra igual que Agregar.

### 7.2 Notificación fija (pantalla 13)
- Notificación persistente "Caudal · Gasto rápido · Total S/ X" con 3 acciones: 2 categorías + "Otra…".
- Tocar categoría → campo de monto dentro de la notificación → enviar → "✓ S/ 18 en Comida · te quedan S/ 82". Sin abrir la app.
- "Otra…" → lista de todas las categorías no fijas.
- Tile en Ajustes rápidos "Gasto Caudal" que abre el mismo panel.
- **Implementación Android**: notificación con acciones + `RemoteInput` (como "responder" de mensajería); Quick Settings con `TileService`; atajos del ícono con `ShortcutManager`; voz con App Actions. **iOS**: App Intents + Atajos (Toque posterior). No usar botones de volumen (requiere Accesibilidad; Play Store lo rechaza).

### 7.3 Perfil y ajustes (pantalla 10) → sección "Acceso rápido"
- Interruptor **Notificación de gasto rápido** (si está apagada, no se muestra la notificación).
- Interruptor **Recordatorio diario** ("¿Gastaste algo hoy?") + **Hora** (8 a. m., 1 p. m., 7 p. m., 9 p. m., 10 p. m.; por defecto 9 p. m.).
- **Categorías del acceso rápido**: "Las más usadas" (auto) o "Elegir yo" (marcar 2 categorías no fijas, se usan como botones de la notificación).
- Mover "Recordatorios" desde Preferencias a esta sección.

---

## 8. Orden sugerido de implementación
1. Modelo de datos y fórmula del total (sección 0).
2. Configuración (1.1, 1.2) y Editar reparto (4).
3. Agregar movimiento (5).
4. Inicio: total, Balance, círculo, fijos, avisos (2).
5. Presupuesto · Cubrir con total (3).
6. Cierre del periodo (6).
7. Acceso rápido: ajustes (7.3), widget (7.1), notificación (7.2).

Pendiente para más adelante (no implementar aún): "Ajustar a mi saldo real", cuentas por lugar (Efectivo/Yape/Banco), cierre automático del periodo, fijos vencidos.

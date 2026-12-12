# Handoff: Caudal — gestor de ingresos y gastos para ahorrar

## Overview
App móvil (iOS-first, 390×844) que ayuda a manejar el flujo del dinero para ahorrar lo máximo posible. Flujo central:
1. El usuario define cada cuánto cobra (semanal / quincenal / mensual) y cuánto.
2. Reparte ese ingreso en **categorías** (sobres): ej. 700 → Movilidad 100, Comida 100, Teléfono 50, Gym 100, Box 100.
3. Lo **no asignado** + lo que **sobre** de cada categoría es el ahorro del periodo.
4. Si una categoría se pasa, se **cubre con el sobrante de otra** (sin tocar el ahorro).
5. Al **cerrar el periodo**, el ahorro se reparte entre **una o varias metas**.
6. Cada meta es una **escalera 3D de 10 peldaños** con un avatar que sube; hay **racha** de periodos con ahorro > 0 (si el sobrante es exactamente 0 o negativo, la racha vuelve a 0).

## About the Design Files
Los archivos de este paquete son **referencias de diseño hechas en HTML**: prototipos que muestran el aspecto y comportamiento previstos, **no código de producción para copiar**. La tarea es **recrearlos en el entorno del proyecto de destino** (React Native, Flutter, SwiftUI, Kotlin, etc.) con sus patrones y librerías. Si aún no hay entorno, elegir el más adecuado (recomendado: React Native/Expo o SwiftUI, por el efecto de vidrio y las animaciones).

Abrir `Caudal App.dc.html` en un navegador (con `support.js` en la misma carpeta) para ver las 10 pantallas interactivas. El archivo contiene la lógica de ejemplo en la clase `Component` (cálculos de presupuesto, reparto, racha, escalera): úsala como especificación de comportamiento.

## Fidelity
**Alta fidelidad (hifi)**: colores, tipografía, espaciados, animaciones e interacciones son finales. Recrear con precisión.

## Design direction
"Liquid glass" estilo Apple, minimalista y claro: superficies translúcidas con desenfoque, cápsulas y burbujas, fondos con manchas de color difuminadas, tinta casi negra.

## Screens / Views (orden en el archivo, ids `p01`…`p10`)
Barra inferior flotante (todas las pantallas): 5 burbujas de 56px con gap 8, centradas, a 24px del borde inferior: Inicio, Calendario (número del día), **+** (negra, acción principal), Metas, Perfil. La pantalla activa se expande en cápsula con etiqueta (altura 56, padding 0 20, texto 15/600). Estilo vidrio: fondo rgba(255,255,255,.4), blur 24 saturate 180%, borde 1px rgba(255,255,255,.8), sombra inset 0 1px 0 #fff + 0 10px 30px rgba(30,40,80,.12).

1. **Tu ingreso (p01)** — Onboarding paso 1/2. Barra de progreso de 2 segmentos. Opciones de frecuencia (tarjetas radio de vidrio, radio 22), input de monto grande (44/600) con chips rápidos (500/700/1000/1500), selector de perfil (Estudiante/Trabajador/Freelance) que sugiere categorías. Botón "Continuar" fijo abajo (58px, radio 29, #1d1d1f).
2. **Reparte tu dinero (p02)** — Paso 2/2. Tarjeta con barra segmentada (altura 14) de lo asignado por color + tramo rayado para "Sin asignar"; monto sin asignar grande; lista de categorías con stepper − / + (pasos de 10); "Nueva categoría"; chips multi-selección de metas destino del sobrante. Botón "Empezar {periodo}".
3. **Inicio (p03)** — Saludo, tarjeta "Total de dinero" (46/600) con ingresos/gastos de 30 días, tarjeta Balance (metas con barra de progreso), tarjeta Distribución: selector Semanal/Quincenal/Mensual, gráfico de dona (SVG, trazos redondeados) donde **mantener pulsado ~350ms un segmento** lo ensancha y muestra en el centro categoría, monto y % del gasto; tocar el centro vuelve a "Todo". Leyenda en chips.
4. **Presupuesto del periodo (p04)** — Disponible grande; filas por categoría con barra (gastado/asignado), texto "Quedan X" / "Faltan X" (rojo #c8321f) y botón **Cubrir** si se pasó → hoja inferior de vidrio con categorías que tienen sobrante ("Usar X"); al elegir se transfiere asignación y aparece toast.
5. **Agregar (p05)** — Toggle − Gasto / + Ingreso, rejilla 3×2 de categorías con icono en círculo de color → hoja de vidrio con monto (46/600), nota y teclado numérico 3×4; "Guardar gasto/ingreso"; el movimiento nuevo se resalta en "Recientes".
6. **Movimientos (p06)** — Resumen 30 días (Ingresos/Gastos/Neto), filtro Todo/Ingresos/Gastos, lista agrupada por día con neto diario.
7. **Calendario (p07)** — Mes en cuadrícula 7 columnas (celdas 46px, radio 14); hoy con borde, día seleccionado en negro; barrita inferior por día: rojo-naranja (gasto, ancho según monto), verde (ingreso), negra (día de cierre). Debajo, movimientos del día seleccionado.
8. **Cierre del periodo (p08)** — "Para ahorrar" (46/600, verde #1a8a57) = ingreso − gastado; desglose (Ingreso, Gastado, Sin asignar, Sobró en categorías). **Reparte tu sobrante**: por cada meta stepper ±10, % y "antes → después"; barra de reparto; atajos "Según mi plan / Partes iguales / Vaciar"; el botón se deshabilita mostrando "Reparte X más" hasta repartir todo. Si ahorro ≤ 0: aviso rojo y racha a cero. Al enviar: tarjeta de resultado con llama (racha) o racha perdida.
9. **Metas · Escalera 3D (p09)** — Pantalla estrella. Escalera en espiral de **10 peldaños** (cada uno = 1/10 de la meta, con su monto escrito) alrededor de una columna, sobre plataforma circular de cristal; cima con **moneda dorada giratoria con el símbolo de moneda** y bandera con el monto objetivo. Avatar (cabeza + cuerpo) camina en espiral hasta el peldaño alcanzado con salto/rebote al aportar; monedas flotantes en los 2 próximos peldaños; peldaño actual brilla y se rellena según avance parcial. Gesto: **arrastrar horizontalmente gira la escena** (0.45°/px); intro: gira de −150° a −38° en 1.8s ease-out cúbico. Al desbloquear un peldaño: confeti (30 piezas, 1.6s) + aviso "¡Peldaño N de 10 desbloqueado!" + vibración. Debajo: monto/objetivo, 10 segmentos de progreso, texto "Próximo peldaño en…", chips de aporte (50/100/200/500) y botón "Aportar". Pestañas para cambiar de meta. Insignia de racha arriba a la derecha.
10. **Perfil (p10)** — Avatar, nombre, rol; 3 tarjetas (Ahorrado, Racha, Metas); filas de configuración (frecuencia, ingreso, categorías, moneda); interruptores Recordatorios y Dinero compartido (52×32, activo #2fc4a0).

## Interactions & Behavior
- Dona: pulsación larga 350ms (configurable) activa segmento; transición stroke-width .3s cubic-bezier(.3,1.5,.5,1).
- Hojas inferiores: translateY .4s cubic-bezier(.2,.9,.3,1) + velo rgba(20,22,30,.22) con blur 4.
- Toasts: bajan desde arriba .4s, duran ~1.9s.
- Avatar: transición 1.3s cubic-bezier(.45,.05,.3,1); salto .8s; bob 1.3s infinito.
- Racha: se suma un periodo cuando ahorro > 0; si es ≤ 0 vuelve a 0. Se muestran los últimos 6 periodos (llama = ok, X = perdido, discontinuo = en curso).
- Estados: botones con active scale .94–.98; deshabilitado = opacity .35.

## State Management
- `freq`, `income`, `profile`, `envs[{id,name,assigned,spent,color}]`
- `txs[{type,cat,amount,note,date}]`, `goals[{id,name,amount,target,color,hist}]`
- `dests[]` + `split{goalId:amount}` (reparto del sobrante), `streak[]`
- Derivados: sin asignar = ingreso − Σassigned; ahorro = ingreso − Σspent; sobrante categoría = assigned − spent; cubrir = mover min(déficit, sobrante) de una categoría a otra; peldaños alcanzados = floor(amount / (target/10)).
- Persistencia y backend: no definidos; implementar según el stack (datos locales + sync opcional).

## Design Tokens
- Tinta: #1d1d1f; texto secundario rgba(29,29,31,.55–.65); fondo #eef0f4.
- Vidrio: fondo rgba(255,255,255,.42), blur 30 saturate 180%, borde 1px rgba(255,255,255,.75), sombra inset 0 1px 0 rgba(255,255,255,.9), 0 8px 30px rgba(30,40,80,.08). Radios: tarjetas 28–32, chips/controles 16–22, botones principales 27–29, burbujas 50%.
- Positivo #1a8a57 / #2fc4a0; alerta #c8321f / #e0483a; llama #ff7a59; oro #ffd35a.
- Colores de categoría/meta: #ff7a59, #5b8cff, #b07cff, #2fc4a0, #ffc23d, #a9a4ad.
- Manchas de fondo: círculos 240–340px, blur 70–90px, opacidad .25–.55.
- Tipografía: SF Pro Display / system (fallback Archivo); títulos de pantalla 32/700 (-.025em), monto hero 46/600 (-.035em), cuerpo 15, secundario 12–13, números con tabular-nums. Mínimo táctil 44px.
- Moneda por defecto "S/" (configurable); formato 1,234.00.

## Assets
Sin imágenes. Iconos: Lucide (home, plus, target, user, flame, etc.; paths en el HTML). Avatar y escena 3D construidos con CSS 3D (transform-style: preserve-3d); en nativo, recrear con SceneKit/RealityKit, three.js/expo-gl o Skia/Reanimated.

## Files
- `Caudal App.dc.html` — diseño final, 10 pantallas interactivas.
- `support.js` — runtime necesario para abrirlo en navegador (no es parte de la app).

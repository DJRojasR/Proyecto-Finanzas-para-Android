# Plata Diaria · Beta 0.2

App Android (Kotlin + Jetpack Compose) que te dice **cuánto puedes gastar hoy** sin quedarte en cero antes de tu próxima plata.

## Cómo abrirlo
1. Android Studio → **File › Open** → esta carpeta.
2. Espera el *Gradle Sync* y ejecuta en un celular o emulador (Android 8.0+).

> Si ya tenías instalada la versión 0.1, la app empezará de cero (en la beta, al cambiar la base de datos se borran los datos de prueba).

## Al entrar: una sola pregunta
**¿Cómo recibes tu dinero?**

| Perfil | Categorías que ve | Calendario por defecto |
|---|---|---|
| 🎓 Estudio y recibo propina | Transporte, Comida, Delivery, Estudios… / Padres, Familia, Cachuelo, Propina | "No sé" (fin de mes); puede elegir semanal, mensual o fecha |
| 💼 Tengo sueldo fijo | Transporte, Comida, Alquiler, Servicios, Salud… / Sueldo, Bonos | Quincenal (15 y fin de mes) |
| 🧑‍💻 Trabajo independiente | Transporte, Comida, Trabajo, Alquiler… / Clientes, Cachuelo, Ventas | Irregular; puede poner fecha exacta |

Todo lo que cambia por perfil está en `domain/Profiles.kt`.
Los saldos y la fecha de pago se piden **después**, desde la tarjeta "Primeros pasos" en Inicio.

## Pantallas
- **Inicio**: tarjeta oscura con "Hoy puedes gastar", billeteras (Efectivo, Yape, Plin, Banco), registro escrito ("menú 12, pasaje 2.50"), cuadrícula de categorías de colores y últimos movimientos.
- **Botón +** (barra flotante): registrar con teclado numérico grande, categoría y billetera.
- **Movimientos**: por mes, con entradas y salidas, filtros y agrupado por día. Toca uno para editarlo o eliminarlo.
- **Análisis**: semana o mes, gráfico de dona por categoría, gasto por día y frases sobre tus hábitos.
- **Metas**: varias metas de ahorro, cada una con su progreso, aportes, retiros y "cuánto guardar por semana". También está la pestaña **Deudas**.
- **Próximamente** (💡 arriba): lo que viene después, incluida la versión 2 para sueldo fijo, y tus ideas.
- **Ajustes** (⚙️): cambiar perfil, calendario de pago, saldos y pagos fijos.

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

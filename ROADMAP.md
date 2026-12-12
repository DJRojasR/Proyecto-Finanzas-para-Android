# Roadmap

## ✅ Hecho (rediseño Caudal)
- [x] Nueva UI completa de las 10 pantallas según el diseño (tokens, vidrio, textos en español)
- [x] Onboarding único: Tu ingreso → Reparte tu dinero
- [x] Presupuesto por categorías con "Cubrir" desde otra categoría
- [x] Cierre del periodo con reparto entre una o varias metas y racha
- [x] Metas con escalera 3D (avatar, monedas, confeti, vibración, arrastrar para girar)
- [x] Crear metas nuevas desde plantillas
- [x] Calendario y Perfil editable (nombre, frecuencia, ingreso, moneda, categorías)
- [x] Persistencia local con capa de datos separada (`CaudalRepository`)
- [x] Recordatorio diario con WorkManager (pendiente de validar en dispositivo)
- [x] Microanimaciones (rama Rojas): saldo con contador animado, tarjetas que entran en cascada, dona y barras que se dibujan desde 0, check animado al guardar, rebote del icono recién registrado, racha de constancia con hitos 3/7/30 en Calendario; respetan "reducir movimiento" (`ui/components/Motion.kt`)
- [x] Planta de dinero como alternativa a la escalera en Metas: semilla → 10 hojas con monedas → flor; el usuario elige la vista por meta (`MoneyPlant.kt`, `GoalStylePrefs.kt`)

## 🔜 Siguiente
- [ ] Mascota financiera (Rive o Lottie) en momentos clave
- [ ] Validar recordatorios y permiso de notificaciones en dispositivo real
- [ ] Migraciones de Room reales (hoy: destructiva)
- [ ] Backend / sincronización: nueva implementación de `CaudalRepository`
- [ ] "Dinero compartido" (invitar pareja o familia)
- [ ] Editar y eliminar movimientos; exportar a CSV
- [ ] Pruebas de UI y de la capa de datos
- [ ] Modo oscuro

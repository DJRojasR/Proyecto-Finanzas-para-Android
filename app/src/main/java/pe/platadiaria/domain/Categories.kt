package pe.platadiaria.domain

import pe.platadiaria.data.MovementType

/**
 * Todas las categorías y las palabras que las reconocen en el registro rápido.
 * Palabras SIN tildes y en minúscula; se comparan como inicio de palabra ("pasaje" reconoce "pasajes").
 * El orden importa: gana la primera categoría que coincide.
 *
 * Qué categorías se MUESTRAN a cada tipo de persona está en [Profiles].
 */
object Categories {

    const val OTROS_GASTOS = "Otros gastos"
    const val OTROS_INGRESOS = "Otros ingresos"
    const val AHORRO = "Ahorro"
    const val RETIRO = "Retiro de meta"
    const val TRANSFERENCIA = "Transferencia"
    /** Categoría "de paso" para un EnvelopeAdjustment que viene de un ingreso ocasional, no de otro sobre. */
    const val SIN_ASIGNAR = "__sin_asignar__"

    /** Ingresos que no son plata "de todos los meses" (propina, regalo): no se mezclan solos con los sobres. */
    val occasionalIncome: List<String> = listOf("Propina", "Regalos")

    fun isOccasionalIncome(category: String): Boolean = category in occasionalIncome

    val expense: List<Pair<String, List<String>>> = listOf(
        "Viajes" to listOf("viaje", "vuelo", "avion", "hotel", "hostal", "airbnb", "tour", "excursion"),
        "Transporte" to listOf(
            "pasaje", "combi", "bus", "micro", "metropolitano", "corredor", "taxi", "uber", "didi",
            "cabify", "indriver", "mototaxi", "moto", "colectivo", "tren", "linea 1", "gasolina", "peaje",
            "estacionamiento",
        ),
        "Comida" to listOf(
            "menu", "almuerzo", "desayuno", "cena", "lonche", "snack", "comida", "pollo", "chifa", "cafe",
            "gaseosa", "galleta", "pan", "fruta", "jugo", "hamburguesa", "pizza", "broaster", "salchipapa",
            "ceviche", "helado", "golosina", "chocolate", "bodega", "agua mineral", "sandwich", "empanada",
        ),
        "Delivery" to listOf("delivery", "rappi", "pedidosya", "pedidos ya"),
        "Estudios" to listOf(
            "copia", "impresion", "libro", "universidad", "uni", "instituto", "pension", "matricula",
            "curso", "util", "cuaderno", "separata", "tesis", "lapicero",
        ),
        "Alquiler" to listOf("alquiler", "renta", "cuarto", "depa", "departamento", "mantenimiento"),
        "Salud" to listOf("farmacia", "pastilla", "medicina", "clinica", "doctor", "consulta", "dentista", "seguro"),
        "Trabajo" to listOf("herramienta", "software", "hosting", "dominio", "material", "insumo", "coworking"),
        "Entretenimiento" to listOf(
            "cine", "juego", "videojuego", "salida", "netflix", "spotify", "disney", "discoteca", "fiesta",
            "tono", "concierto", "partido", "cerveza", "chela", "trago", "steam",
        ),
        "Personal" to listOf(
            "ropa", "zapatilla", "polo", "pantalon", "corte", "peluqueria", "barberia", "higiene",
            "shampoo", "jabon", "perfume",
        ),
        "Servicios" to listOf("recarga", "internet", "plan", "celular", "luz", "agua", "telefono", "cable", "balon de gas"),
        "Casa y familia" to listOf("casa", "mercado", "supermercado", "plaza vea", "tottus", "metro", "regalo", "familia"),
    )

    val income: List<Pair<String, List<String>>> = listOf(
        "Padres" to listOf("papa", "mama", "padre", "madre", "viejo", "vieja", "mesada"),
        "Familia" to listOf("tio", "tia", "abuel", "herman", "prim", "padrino", "madrina"),
        "Sueldo" to listOf("sueldo", "quincena", "salario", "planilla", "adelanto"),
        "Bonos" to listOf("gratificacion", "grati", "bono", "cts", "utilidades", "aguinaldo"),
        "Clientes" to listOf("cliente", "proyecto", "factura", "honorario", "recibo por"),
        "Cachuelo" to listOf("cachuelo", "chamba", "trabajo", "freelance", "servicio", "clase", "extra"),
        "Propina" to listOf("propina"),
        "Ventas" to listOf("vendi", "venta"),
        "Regalos" to listOf("regal", "cumple"),
    )

    val expenseNames: List<String> = expense.map { it.first } + OTROS_GASTOS
    val incomeNames: List<String> = income.map { it.first } + OTROS_INGRESOS

    fun namesFor(type: MovementType): List<String> = when (type) {
        MovementType.INGRESO -> incomeNames
        MovementType.GASTO -> expenseNames
        MovementType.AHORRO -> listOf(AHORRO)
        MovementType.RETIRO -> listOf(RETIRO)
        MovementType.TRANSFERENCIA -> listOf(TRANSFERENCIA)
    }

    fun defaultFor(type: MovementType): String = when (type) {
        MovementType.INGRESO -> OTROS_INGRESOS
        MovementType.GASTO -> OTROS_GASTOS
        MovementType.AHORRO -> AHORRO
        MovementType.RETIRO -> RETIRO
        MovementType.TRANSFERENCIA -> TRANSFERENCIA
    }
}

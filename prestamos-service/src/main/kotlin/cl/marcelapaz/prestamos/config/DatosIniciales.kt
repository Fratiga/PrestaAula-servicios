package cl.marcelapaz.prestamos.config

import cl.marcelapaz.prestamos.model.Condicion
import cl.marcelapaz.prestamos.model.EstadoPrestamo
import cl.marcelapaz.prestamos.model.Prestamo
import cl.marcelapaz.prestamos.repository.PrestamoRepository
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Carga un historial de ejemplo la primera vez que el servicio arranca con la base vacía:
 * préstamos devueltos (algunos con incidentes) y unas reservas vigentes.
 * Los equipos son los de DatosIniciales del microservicio de equipos: sus ids van del 1 al 11 en este orden.
 */
@Component
class DatosIniciales(private val repositorio: PrestamoRepository) : ApplicationRunner {

    private data class Bloque(val inicio: LocalTime, val fin: LocalTime)

    private data class Incidente(val codigo: String, val diasAtras: Int, val bloque: Int, val condicion: Condicion, val detalle: String)

    private val codigos = listOf(
        "NB-001", "NB-002", "NB-003", "NB-004", "TB-001", "TB-002", "PY-001", "PY-002", "HD-001", "HD-002", "OT-001"
    )

    private val bloques = listOf(
        Bloque(LocalTime.of(8, 0), LocalTime.of(8, 45)),
        Bloque(LocalTime.of(8, 45), LocalTime.of(9, 30)),
        Bloque(LocalTime.of(9, 45), LocalTime.of(10, 30)),
        Bloque(LocalTime.of(10, 30), LocalTime.of(11, 15)),
        Bloque(LocalTime.of(11, 30), LocalTime.of(12, 15)),
        Bloque(LocalTime.of(12, 15), LocalTime.of(13, 0)),
        Bloque(LocalTime.of(14, 0), LocalTime.of(14, 45)),
        Bloque(LocalTime.of(14, 45), LocalTime.of(15, 30))
    )

    private val docentes = listOf(
        "Carolina Muñoz" to "carolina.munoz@colegio.cl",
        "Felipe Rojas" to "felipe.rojas@colegio.cl",
        "Daniela Soto" to "daniela.soto@colegio.cl",
        "Jorge Vidal" to "jorge.vidal@colegio.cl"
    )

    private val cursos = listOf("3°A", "5°B", "7°A", "8°B", "1° medio A", "2° medio B")

    private val incidentes = listOf(
        Incidente("NB-003", 9, 3, Condicion.DANADO, "Pantalla trizada en la esquina inferior derecha"),
        Incidente("NB-003", 5, 2, Condicion.CON_DETALLES, "Se devolvió sin el cargador"),
        Incidente("NB-003", 2, 5, Condicion.DANADO, "Teclado con varias teclas desprendidas"),
        Incidente("PY-001", 7, 4, Condicion.CON_DETALLES, "No se devolvió el control remoto"),
        Incidente("PY-001", 3, 6, Condicion.CON_DETALLES, "Lente con marcas de polvo"),
        Incidente("TB-002", 4, 1, Condicion.CON_DETALLES, "Funda protectora rota")
    )

    override fun run(args: ApplicationArguments) {
        if (repositorio.count() > 0) return
        val hoy = LocalDate.now()
        val ahoraMs = System.currentTimeMillis()
        val usados = mutableSetOf<Triple<Long, LocalDate, Int>>()
        val lista = mutableListOf<Prestamo>()

        fun idDe(codigo: String) = codigos.indexOf(codigo) + 1L

        fun registrarDevuelto(
            codigo: String, fecha: LocalDate, bloque: Int, docente: Pair<String, String>, curso: String,
            condicion: Condicion, detalle: String
        ) {
            if (!usados.add(Triple(idDe(codigo), fecha, bloque))) return
            val b = bloques[bloque - 1]
            lista += Prestamo(
                equipoId = idDe(codigo), docenteNombre = docente.first, docenteCorreo = docente.second, curso = curso,
                fecha = fecha, bloque = bloque, estado = EstadoPrestamo.DEVUELTO,
                creadoEn = epoch(fecha.minusDays(1), LocalTime.of(15, 0)),
                retiradoEn = epoch(fecha, b.inicio), devueltoEn = epoch(fecha, b.fin),
                condicion = condicion, observaciones = detalle
            )
        }

        val dias = generateSequence(hoy.minusDays(1)) { it.minusDays(1) }.filter(::esDiaHabil).take(12).toList()

        // Historial "normal": devueltos en buen estado, repartidos con una fórmula fija para que siempre salga igual.
        var semilla = 11L
        fun siguiente(limite: Int): Int {
            semilla = (semilla * 1103515245L + 12345L) and 0x7fffffffL
            return (semilla % limite).toInt()
        }
        dias.forEach { dia ->
            repeat(3) {
                val codigo = codigos[siguiente(codigos.size)]
                val bloque = 1 + siguiente(bloques.size)
                val docente = docentes[siguiente(docentes.size)]
                val curso = cursos[siguiente(cursos.size)]
                registrarDevuelto(codigo, dia, bloque, docente, curso, Condicion.BUENO, "")
            }
        }

        // Devoluciones con problemas: sirven para el reporte de equipos con incidencias frecuentes.
        incidentes.forEachIndexed { indice, i ->
            registrarDevuelto(
                i.codigo, dias[i.diasAtras.coerceAtMost(dias.lastIndex)], i.bloque,
                docentes[indice % docentes.size], cursos[(indice * 2) % cursos.size], i.condicion, i.detalle
            )
        }

        // Situación actual: un equipo retirado y algunas reservas vigentes.
        val habil = proximoDiaHabil(hoy)
        val manana = proximoDiaHabil(habil.plusDays(1))
        fun vigente(codigo: String, fecha: LocalDate, bloque: Int, docente: Pair<String, String>, curso: String, estado: EstadoPrestamo) {
            lista += Prestamo(
                equipoId = idDe(codigo), docenteNombre = docente.first, docenteCorreo = docente.second, curso = curso,
                fecha = fecha, bloque = bloque, estado = estado, creadoEn = ahoraMs,
                retiradoEn = if (estado == EstadoPrestamo.RETIRADO) ahoraMs else null
            )
        }
        vigente("NB-002", habil, 1, docentes[1], "8°B", EstadoPrestamo.RETIRADO)
        vigente("TB-001", habil, 7, docentes[0], "3°A", EstadoPrestamo.RESERVADO)
        vigente("PY-001", manana, 2, docentes[2], "5°B", EstadoPrestamo.RESERVADO)
        vigente("NB-001", manana, 3, docentes[3], "1° medio A", EstadoPrestamo.RESERVADO)

        repositorio.saveAll(lista)
    }

    private fun epoch(fecha: LocalDate, hora: LocalTime): Long =
        fecha.atTime(hora).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun esDiaHabil(f: LocalDate) = f.dayOfWeek != DayOfWeek.SATURDAY && f.dayOfWeek != DayOfWeek.SUNDAY

    private fun proximoDiaHabil(fecha: LocalDate): LocalDate {
        var dia = fecha
        while (!esDiaHabil(dia)) dia = dia.plusDays(1)
        return dia
    }
}

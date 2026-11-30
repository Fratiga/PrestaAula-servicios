package cl.marcelapaz.prestamos.service

import cl.marcelapaz.prestamos.client.EquipoCatalogo
import cl.marcelapaz.prestamos.dto.DevolucionRequest
import cl.marcelapaz.prestamos.dto.ReservaRequest
import cl.marcelapaz.prestamos.model.Condicion
import cl.marcelapaz.prestamos.model.EstadoPrestamo
import cl.marcelapaz.prestamos.model.Prestamo
import cl.marcelapaz.prestamos.repository.PrestamoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.DayOfWeek

class NoEncontradoException(mensaje: String) : RuntimeException(mensaje)

/** La petición es válida en su forma pero no cumple una regla (por ejemplo, un bloque final anterior al inicial). */
class ReglaIncumplidaException(mensaje: String) : RuntimeException(mensaje)

/** El pedido choca con el estado actual (horario ocupado, estado que no permite el cambio…). */
class ConflictoException(mensaje: String) : RuntimeException(mensaje)

/** Reglas de las reservas y los préstamos. El controlador solo recibe la petición y delega aquí. */
@Service
@Transactional
class PrestamoService(
    private val repositorio: PrestamoRepository,
    private val equipos: EquipoCatalogo
) {

    @Transactional(readOnly = true)
    fun listar(equipoId: Long?, docenteCorreo: String?): List<Prestamo> = when {
        equipoId != null -> repositorio.findByEquipoIdOrderByFechaDescBloqueDesc(equipoId)
        !docenteCorreo.isNullOrBlank() -> repositorio.findByDocenteCorreoIgnoreCaseOrderByFechaDescBloqueDesc(docenteCorreo)
        else -> repositorio.findAll().sortedWith(compareByDescending<Prestamo> { it.fecha }.thenByDescending { it.bloque })
    }

    @Transactional(readOnly = true)
    fun obtener(id: Long): Prestamo =
        repositorio.findById(id).orElseThrow { NoEncontradoException("No existe el préstamo $id") }

    fun reservar(datos: ReservaRequest): Prestamo {
        val equipoId = datos.equipoId!!
        val fecha = datos.fecha!!
        val desde = datos.bloque!!
        val hasta = datos.bloqueFin ?: desde

        if (hasta < desde) throw ReglaIncumplidaException("El bloque final no puede ser anterior al inicial")
        if (fecha.dayOfWeek == DayOfWeek.SATURDAY || fecha.dayOfWeek == DayOfWeek.SUNDAY) {
            throw ReglaIncumplidaException("Solo se puede reservar de lunes a viernes")
        }

        val equipo = equipos.obtener(equipoId) ?: throw NoEncontradoException("No existe el equipo $equipoId")
        if (!equipo.activo) throw ConflictoException("El equipo ya no está en el inventario")
        if (equipo.enMantencion) throw ConflictoException("El equipo está en mantención")

        if (datos.inmediato && repositorio.existsByEquipoIdAndEstado(equipoId, EstadoPrestamo.RETIRADO)) {
            throw ConflictoException("El equipo está retirado y aún no se devuelve")
        }
        if (repositorio.contarConflictos(equipoId, fecha, desde, hasta) > 0) {
            throw ConflictoException("Ese equipo ya está reservado en parte de ese horario")
        }

        val ahora = System.currentTimeMillis()
        return repositorio.save(
            Prestamo(
                equipoId = equipoId,
                docenteNombre = datos.docenteNombre.orEmpty().trim(),
                docenteCorreo = datos.docenteCorreo.orEmpty().trim(),
                curso = datos.curso.orEmpty().trim(),
                fecha = fecha,
                bloque = desde,
                bloqueFin = hasta,
                estado = if (datos.inmediato) EstadoPrestamo.RETIRADO else EstadoPrestamo.RESERVADO,
                creadoEn = ahora,
                retiradoEn = if (datos.inmediato) ahora else null
            )
        )
    }

    fun retirar(id: Long): Prestamo {
        val prestamo = obtener(id)
        exigirEstado(prestamo, EstadoPrestamo.RESERVADO, "retirar")
        prestamo.estado = EstadoPrestamo.RETIRADO
        prestamo.retiradoEn = System.currentTimeMillis()
        return repositorio.save(prestamo)
    }

    fun cancelar(id: Long): Prestamo {
        val prestamo = obtener(id)
        exigirEstado(prestamo, EstadoPrestamo.RESERVADO, "cancelar")
        prestamo.estado = EstadoPrestamo.CANCELADO
        return repositorio.save(prestamo)
    }

    fun devolver(id: Long, datos: DevolucionRequest): Prestamo {
        val prestamo = obtener(id)
        exigirEstado(prestamo, EstadoPrestamo.RETIRADO, "devolver")
        val condicion = datos.condicion!!
        val observaciones = datos.observaciones.orEmpty().trim()
        if (condicion != Condicion.BUENO && observaciones.isBlank()) {
            throw ReglaIncumplidaException("Describe el problema cuando el equipo no vuelve en buen estado")
        }
        prestamo.estado = EstadoPrestamo.DEVUELTO
        prestamo.devueltoEn = System.currentTimeMillis()
        prestamo.condicion = condicion
        prestamo.observaciones = observaciones
        val guardado = repositorio.save(prestamo)
        // Un equipo que vuelve dañado queda en mantención hasta que el encargado lo repare.
        if (condicion == Condicion.DANADO) equipos.marcarEnMantencion(guardado.equipoId)
        return guardado
    }

    private fun exigirEstado(prestamo: Prestamo, esperado: EstadoPrestamo, accion: String) {
        if (prestamo.estado != esperado) {
            throw ConflictoException("No se puede $accion un préstamo que está ${prestamo.estado.name.lowercase()}")
        }
    }
}

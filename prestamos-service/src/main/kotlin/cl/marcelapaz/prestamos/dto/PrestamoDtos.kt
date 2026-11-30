package cl.marcelapaz.prestamos.dto

import cl.marcelapaz.prestamos.model.Condicion
import cl.marcelapaz.prestamos.model.EstadoPrestamo
import cl.marcelapaz.prestamos.model.Prestamo
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.LocalDate

/** Lo que la app envía para reservar un equipo o registrar un préstamo inmediato. */
data class ReservaRequest(
    @field:NotNull(message = "Indica el equipo")
    val equipoId: Long?,

    @field:NotBlank(message = "Ingresa el nombre del docente")
    @field:Size(min = 3, max = 40, message = "El nombre del docente debe tener entre 3 y 40 caracteres")
    val docenteNombre: String?,

    val docenteCorreo: String? = "",

    @field:NotBlank(message = "Ingresa el curso")
    @field:Pattern(
        regexp = "(?i)^([1-8]°\\s?[A-D]|[1-4]°\\s?medio\\s?[A-D]|(pre-?)?k[ií]nder\\s?[A-D]?)$",
        message = "El curso debe verse así: 7°A o 2° medio B"
    )
    val curso: String?,

    @field:NotNull(message = "Indica la fecha")
    val fecha: LocalDate?,

    @field:NotNull(message = "Indica el bloque de inicio")
    @field:Min(value = 1, message = "Los bloques van de 1 a 8")
    @field:Max(value = 8, message = "Los bloques van de 1 a 8")
    val bloque: Int?,

    @field:Min(value = 1, message = "Los bloques van de 1 a 8")
    @field:Max(value = 8, message = "Los bloques van de 1 a 8")
    val bloqueFin: Int? = null,

    /** true cuando el equipo sale ahora mismo: el préstamo nace como RETIRADO. */
    val inmediato: Boolean = false
)

/** Cuerpo de PATCH /api/prestamos/{id}/devolver. */
data class DevolucionRequest(
    @field:NotNull(message = "Indica en qué estado vuelve el equipo")
    val condicion: Condicion?,

    @field:Size(max = 200, message = "Las observaciones admiten hasta 200 caracteres")
    val observaciones: String? = ""
)

/** Lo que el servicio devuelve a la app. */
data class PrestamoRespuesta(
    val id: Long,
    val equipoId: Long,
    val docenteNombre: String,
    val docenteCorreo: String,
    val curso: String,
    val fecha: LocalDate,
    val bloque: Int,
    val bloqueFin: Int,
    val estado: EstadoPrestamo,
    val creadoEn: Long,
    val retiradoEn: Long?,
    val devueltoEn: Long?,
    val condicion: Condicion?,
    val observaciones: String
)

fun Prestamo.aRespuesta() = PrestamoRespuesta(
    id = id,
    equipoId = equipoId,
    docenteNombre = docenteNombre,
    docenteCorreo = docenteCorreo,
    curso = curso,
    fecha = fecha,
    bloque = bloque,
    bloqueFin = bloqueFin,
    estado = estado,
    creadoEn = creadoEn,
    retiradoEn = retiradoEn,
    devueltoEn = devueltoEn,
    condicion = condicion,
    observaciones = observaciones
)

/** Cuerpo de las respuestas de error: la app muestra este mensaje tal cual. */
data class ErrorRespuesta(val mensaje: String)

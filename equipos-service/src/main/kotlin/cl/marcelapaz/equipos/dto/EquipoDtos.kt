package cl.marcelapaz.equipos.dto

import cl.marcelapaz.equipos.model.Equipo
import cl.marcelapaz.equipos.model.TipoEquipo
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

/** Lo que la app envía para crear o modificar un equipo. */
data class EquipoRequest(
    @field:NotNull(message = "Indica el tipo de equipo")
    val tipo: TipoEquipo?,

    @field:NotBlank(message = "Ingresa la marca")
    @field:Size(max = 30, message = "La marca admite hasta 30 caracteres")
    val marca: String?,

    @field:Size(max = 40, message = "El modelo admite hasta 40 caracteres")
    val modelo: String? = "",

    @field:NotBlank(message = "Ingresa el código")
    @field:Pattern(regexp = "^[A-Z]{2,3}-\\d{3}$", message = "El código debe verse así: NB-001")
    val codigo: String?,

    @field:Size(max = 200, message = "Las observaciones admiten hasta 200 caracteres")
    val observaciones: String? = ""
)

/** Cuerpo de PATCH /api/equipos/{id}/mantencion. */
data class MantencionRequest(val enMantencion: Boolean)

/** Lo que el servicio devuelve a la app. */
data class EquipoRespuesta(
    val id: Long,
    val tipo: TipoEquipo,
    val marca: String,
    val modelo: String,
    val codigo: String,
    val enMantencion: Boolean,
    val activo: Boolean,
    val observaciones: String,
    val fechaAlta: Long
)

fun Equipo.aRespuesta() = EquipoRespuesta(
    id = id,
    tipo = tipo,
    marca = marca,
    modelo = modelo,
    codigo = codigo,
    enMantencion = enMantencion,
    activo = activo,
    observaciones = observaciones,
    fechaAlta = fechaAlta
)

/** Cuerpo de las respuestas de error: la app muestra este mensaje tal cual. */
data class ErrorRespuesta(val mensaje: String)

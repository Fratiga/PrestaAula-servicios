package cl.marcelapaz.prestamos.controller

import cl.marcelapaz.prestamos.client.ServicioNoDisponibleException
import cl.marcelapaz.prestamos.dto.ErrorRespuesta
import cl.marcelapaz.prestamos.service.ConflictoException
import cl.marcelapaz.prestamos.service.NoEncontradoException
import cl.marcelapaz.prestamos.service.ReglaIncumplidaException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** Convierte las excepciones en respuestas HTTP con un mensaje que la app puede mostrar. */
@RestControllerAdvice
class ManejadorErrores {

    @ExceptionHandler(NoEncontradoException::class)
    fun noEncontrado(e: NoEncontradoException) = respuesta(HttpStatus.NOT_FOUND, e.message)

    @ExceptionHandler(ConflictoException::class)
    fun conflicto(e: ConflictoException) = respuesta(HttpStatus.CONFLICT, e.message)

    @ExceptionHandler(ReglaIncumplidaException::class)
    fun regla(e: ReglaIncumplidaException) = respuesta(HttpStatus.UNPROCESSABLE_ENTITY, e.message)

    @ExceptionHandler(ServicioNoDisponibleException::class)
    fun servicioCaido(e: ServicioNoDisponibleException) = respuesta(HttpStatus.SERVICE_UNAVAILABLE, e.message)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun invalido(e: MethodArgumentNotValidException) =
        respuesta(HttpStatus.BAD_REQUEST, e.bindingResult.fieldErrors.firstOrNull()?.defaultMessage ?: "Datos inválidos")

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun cuerpoIlegible(e: HttpMessageNotReadableException) = respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es válido")

    private fun respuesta(estado: HttpStatus, mensaje: String?) =
        ResponseEntity.status(estado).body(ErrorRespuesta(mensaje ?: estado.reasonPhrase))
}

package cl.marcelapaz.equipos.controller

import cl.marcelapaz.equipos.dto.ErrorRespuesta
import cl.marcelapaz.equipos.service.ConflictoException
import cl.marcelapaz.equipos.service.NoEncontradoException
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

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun invalido(e: MethodArgumentNotValidException) =
        respuesta(HttpStatus.BAD_REQUEST, e.bindingResult.fieldErrors.firstOrNull()?.defaultMessage ?: "Datos inválidos")

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun cuerpoIlegible(e: HttpMessageNotReadableException) = respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es válido")

    private fun respuesta(estado: HttpStatus, mensaje: String?) =
        ResponseEntity.status(estado).body(ErrorRespuesta(mensaje ?: estado.reasonPhrase))
}

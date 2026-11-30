package cl.marcelapaz.prestamos.controller

import cl.marcelapaz.prestamos.dto.DevolucionRequest
import cl.marcelapaz.prestamos.dto.PrestamoRespuesta
import cl.marcelapaz.prestamos.dto.ReservaRequest
import cl.marcelapaz.prestamos.dto.aRespuesta
import cl.marcelapaz.prestamos.service.PrestamoService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/** Endpoints de reservas y préstamos: /api/prestamos. */
@RestController
@RequestMapping("/api/prestamos")
class PrestamoController(private val servicio: PrestamoService) {

    @GetMapping
    fun listar(
        @RequestParam(required = false) equipoId: Long?,
        @RequestParam(required = false) docenteCorreo: String?
    ): List<PrestamoRespuesta> = servicio.listar(equipoId, docenteCorreo).map { it.aRespuesta() }

    @GetMapping("/{id}")
    fun obtener(@PathVariable id: Long): PrestamoRespuesta = servicio.obtener(id).aRespuesta()

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun reservar(@Valid @RequestBody datos: ReservaRequest): PrestamoRespuesta = servicio.reservar(datos).aRespuesta()

    @PatchMapping("/{id}/retirar")
    fun retirar(@PathVariable id: Long): PrestamoRespuesta = servicio.retirar(id).aRespuesta()

    @PatchMapping("/{id}/cancelar")
    fun cancelar(@PathVariable id: Long): PrestamoRespuesta = servicio.cancelar(id).aRespuesta()

    @PatchMapping("/{id}/devolver")
    fun devolver(@PathVariable id: Long, @Valid @RequestBody datos: DevolucionRequest): PrestamoRespuesta =
        servicio.devolver(id, datos).aRespuesta()
}

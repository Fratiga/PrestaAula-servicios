package cl.marcelapaz.equipos.controller

import cl.marcelapaz.equipos.dto.EquipoRequest
import cl.marcelapaz.equipos.dto.EquipoRespuesta
import cl.marcelapaz.equipos.dto.MantencionRequest
import cl.marcelapaz.equipos.dto.aRespuesta
import cl.marcelapaz.equipos.service.EquipoService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/** Endpoints del inventario: /api/equipos. Cada método corresponde a una operación del CRUD. */
@RestController
@RequestMapping("/api/equipos")
class EquipoController(private val servicio: EquipoService) {

    @GetMapping
    fun listar(@RequestParam(defaultValue = "false") soloActivos: Boolean): List<EquipoRespuesta> =
        servicio.listar(soloActivos).map { it.aRespuesta() }

    @GetMapping("/{id}")
    fun obtener(@PathVariable id: Long): EquipoRespuesta = servicio.obtener(id).aRespuesta()

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(@Valid @RequestBody datos: EquipoRequest): EquipoRespuesta = servicio.crear(datos).aRespuesta()

    @PutMapping("/{id}")
    fun actualizar(@PathVariable id: Long, @Valid @RequestBody datos: EquipoRequest): EquipoRespuesta =
        servicio.actualizar(id, datos).aRespuesta()

    @PatchMapping("/{id}/mantencion")
    fun cambiarMantencion(@PathVariable id: Long, @RequestBody datos: MantencionRequest): EquipoRespuesta =
        servicio.cambiarMantencion(id, datos.enMantencion).aRespuesta()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun darDeBaja(@PathVariable id: Long) = servicio.darDeBaja(id)
}

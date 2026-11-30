package cl.marcelapaz.equipos

import cl.marcelapaz.equipos.dto.EquipoRequest
import cl.marcelapaz.equipos.model.TipoEquipo
import cl.marcelapaz.equipos.repository.EquipoRepository
import cl.marcelapaz.equipos.service.ConflictoException
import cl.marcelapaz.equipos.service.EquipoService
import cl.marcelapaz.equipos.service.NoEncontradoException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest

@DataJpaTest
class EquipoServiceTest @Autowired constructor(private val repositorio: EquipoRepository) {

    private lateinit var servicio: EquipoService

    @BeforeEach
    fun preparar() {
        servicio = EquipoService(repositorio)
    }

    private fun datos(codigo: String = "NB-001", marca: String = "Lenovo") =
        EquipoRequest(tipo = TipoEquipo.NOTEBOOK, marca = marca, modelo = " ThinkPad ", codigo = codigo, observaciones = "")

    @Test
    fun `crear un equipo lo guarda con id y los textos limpios`() {
        val equipo = servicio.crear(datos())

        assertTrue(equipo.id > 0)
        assertEquals("ThinkPad", equipo.modelo)
        assertTrue(equipo.activo)
        assertFalse(equipo.enMantencion)
    }

    @Test
    fun `no puede haber dos equipos con el mismo codigo`() {
        servicio.crear(datos("NB-001"))

        assertThrows(ConflictoException::class.java) { servicio.crear(datos("NB-001", marca = "HP")) }
    }

    @Test
    fun `actualizar cambia los datos pero no admite el codigo de otro equipo`() {
        val a = servicio.crear(datos("NB-001"))
        servicio.crear(datos("NB-002"))

        val cambiado = servicio.actualizar(a.id, datos("NB-001", marca = "Dell"))
        assertEquals("Dell", cambiado.marca)
        assertThrows(ConflictoException::class.java) { servicio.actualizar(a.id, datos("NB-002")) }
    }

    @Test
    fun `la mantencion se cambia y se revierte`() {
        val equipo = servicio.crear(datos())

        assertTrue(servicio.cambiarMantencion(equipo.id, true).enMantencion)
        assertFalse(servicio.cambiarMantencion(equipo.id, false).enMantencion)
    }

    @Test
    fun `dar de baja conserva el equipo pero lo oculta de los activos`() {
        val equipo = servicio.crear(datos())

        servicio.darDeBaja(equipo.id)

        assertFalse(servicio.obtener(equipo.id).activo)
        assertTrue(servicio.listar(soloActivos = true).isEmpty())
        assertEquals(1, servicio.listar(soloActivos = false).size)
        assertThrows(ConflictoException::class.java) { servicio.cambiarMantencion(equipo.id, true) }
    }

    @Test
    fun `un equipo inexistente da no encontrado`() {
        assertThrows(NoEncontradoException::class.java) { servicio.obtener(999) }
        assertThrows(NoEncontradoException::class.java) { servicio.darDeBaja(999) }
        assertThrows(NoEncontradoException::class.java) { servicio.actualizar(999, datos()) }
    }
}

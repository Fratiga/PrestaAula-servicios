package cl.marcelapaz.prestamos

import cl.marcelapaz.prestamos.client.EquipoCatalogo
import cl.marcelapaz.prestamos.client.EquipoInfo
import cl.marcelapaz.prestamos.client.ServicioNoDisponibleException
import cl.marcelapaz.prestamos.dto.DevolucionRequest
import cl.marcelapaz.prestamos.dto.ReservaRequest
import cl.marcelapaz.prestamos.model.Condicion
import cl.marcelapaz.prestamos.model.EstadoPrestamo
import cl.marcelapaz.prestamos.repository.PrestamoRepository
import cl.marcelapaz.prestamos.service.ConflictoException
import cl.marcelapaz.prestamos.service.NoEncontradoException
import cl.marcelapaz.prestamos.service.PrestamoService
import cl.marcelapaz.prestamos.service.ReglaIncumplidaException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import java.time.LocalDate

/** Un catálogo de equipos falso: así se prueban las reglas de préstamos sin levantar el otro servicio. */
class CatalogoFalso : EquipoCatalogo {
    val equipos = mutableMapOf<Long, EquipoInfo>()
    val enMantencionPedida = mutableListOf<Long>()
    var caido = false

    override fun obtener(id: Long): EquipoInfo? {
        if (caido) throw ServicioNoDisponibleException("No hay conexión con el servicio de equipos")
        return equipos[id]
    }

    override fun marcarEnMantencion(id: Long) {
        enMantencionPedida += id
    }
}

@DataJpaTest
class PrestamoServiceTest @Autowired constructor(private val repositorio: PrestamoRepository) {

    private val catalogo = CatalogoFalso()
    private lateinit var servicio: PrestamoService

    // Un lunes y un sábado fijos: las reglas de calendario no dependen del día en que se ejecuten las pruebas.
    private val lunes = LocalDate.of(2026, 11, 2)
    private val sabado = LocalDate.of(2026, 11, 7)

    @BeforeEach
    fun preparar() {
        catalogo.equipos[1] = EquipoInfo(1, "NB-001", enMantencion = false, activo = true)
        catalogo.equipos[2] = EquipoInfo(2, "NB-002", enMantencion = true, activo = true)
        catalogo.equipos[3] = EquipoInfo(3, "NB-003", enMantencion = false, activo = false)
        servicio = PrestamoService(repositorio, catalogo)
    }

    private fun reserva(
        equipoId: Long = 1, fecha: LocalDate = lunes, bloque: Int = 3, bloqueFin: Int? = 4, inmediato: Boolean = false, curso: String = "7°A"
    ) = ReservaRequest(
        equipoId = equipoId, docenteNombre = "  Carolina Muñoz ", docenteCorreo = "carolina.munoz@colegio.cl",
        curso = curso, fecha = fecha, bloque = bloque, bloqueFin = bloqueFin, inmediato = inmediato
    )

    @Test
    fun `una reserva queda guardada como RESERVADO con los datos limpios`() {
        val prestamo = servicio.reservar(reserva())

        assertTrue(prestamo.id > 0)
        assertEquals(EstadoPrestamo.RESERVADO, prestamo.estado)
        assertEquals("Carolina Muñoz", prestamo.docenteNombre)
        assertEquals(3, prestamo.bloque)
        assertEquals(4, prestamo.bloqueFin)
    }

    @Test
    fun `sin bloque final la reserva ocupa solo el bloque inicial`() {
        assertEquals(3, servicio.reservar(reserva(bloqueFin = null)).bloqueFin)
    }

    @Test
    fun `una reserva que se cruza aunque sea en un bloque se rechaza`() {
        servicio.reservar(reserva(bloque = 3, bloqueFin = 4))

        assertThrows(ConflictoException::class.java) { servicio.reservar(reserva(bloque = 4, bloqueFin = 5)) }
        assertThrows(ConflictoException::class.java) { servicio.reservar(reserva(bloque = 2, bloqueFin = 3)) }
        assertThrows(ConflictoException::class.java) { servicio.reservar(reserva(bloque = 1, bloqueFin = 8)) }
    }

    @Test
    fun `bloques contiguos o de otro dia o de otro equipo no chocan`() {
        servicio.reservar(reserva(bloque = 3, bloqueFin = 4))
        catalogo.equipos[4] = EquipoInfo(4, "TB-001", enMantencion = false, activo = true)

        assertNotNull(servicio.reservar(reserva(bloque = 5, bloqueFin = 6)))
        assertNotNull(servicio.reservar(reserva(fecha = lunes.plusDays(1), bloque = 3, bloqueFin = 4)))
        assertNotNull(servicio.reservar(reserva(equipoId = 4, bloque = 3, bloqueFin = 4)))
    }

    @Test
    fun `una reserva cancelada libera el horario`() {
        val primera = servicio.reservar(reserva(bloque = 3, bloqueFin = 4))
        servicio.cancelar(primera.id)

        assertNotNull(servicio.reservar(reserva(bloque = 3, bloqueFin = 4)))
    }

    @Test
    fun `no se reserva en fin de semana ni con el rango al reves`() {
        assertThrows(ReglaIncumplidaException::class.java) { servicio.reservar(reserva(fecha = sabado)) }
        assertThrows(ReglaIncumplidaException::class.java) { servicio.reservar(reserva(bloque = 5, bloqueFin = 3)) }
    }

    @Test
    fun `no se reserva un equipo que no existe esta en mantencion o esta dado de baja`() {
        assertThrows(NoEncontradoException::class.java) { servicio.reservar(reserva(equipoId = 99)) }
        assertThrows(ConflictoException::class.java) { servicio.reservar(reserva(equipoId = 2)) }
        assertThrows(ConflictoException::class.java) { servicio.reservar(reserva(equipoId = 3)) }
    }

    @Test
    fun `si el servicio de equipos no responde no se puede reservar`() {
        catalogo.caido = true

        assertThrows(ServicioNoDisponibleException::class.java) { servicio.reservar(reserva()) }
    }

    @Test
    fun `un prestamo inmediato nace retirado y bloquea otro inmediato del mismo equipo`() {
        val inmediato = servicio.reservar(reserva(inmediato = true))

        assertEquals(EstadoPrestamo.RETIRADO, inmediato.estado)
        assertNotNull(inmediato.retiradoEn)
        assertThrows(ConflictoException::class.java) { servicio.reservar(reserva(bloque = 7, bloqueFin = 7, inmediato = true)) }
    }

    @Test
    fun `retirar cancelar y devolver siguen el orden de los estados`() {
        val prestamo = servicio.reservar(reserva())

        assertEquals(EstadoPrestamo.RETIRADO, servicio.retirar(prestamo.id).estado)
        assertThrows(ConflictoException::class.java) { servicio.retirar(prestamo.id) }
        assertThrows(ConflictoException::class.java) { servicio.cancelar(prestamo.id) }

        val devuelto = servicio.devolver(prestamo.id, DevolucionRequest(Condicion.BUENO, ""))
        assertEquals(EstadoPrestamo.DEVUELTO, devuelto.estado)
        assertNotNull(devuelto.devueltoEn)
        assertThrows(ConflictoException::class.java) { servicio.devolver(prestamo.id, DevolucionRequest(Condicion.BUENO, "")) }
    }

    @Test
    fun `no se devuelve algo que no esta retirado`() {
        val prestamo = servicio.reservar(reserva())

        assertThrows(ConflictoException::class.java) { servicio.devolver(prestamo.id, DevolucionRequest(Condicion.BUENO, "")) }
    }

    @Test
    fun `devolver con detalles o danado exige describir el problema`() {
        val prestamo = servicio.reservar(reserva())
        servicio.retirar(prestamo.id)

        assertThrows(ReglaIncumplidaException::class.java) { servicio.devolver(prestamo.id, DevolucionRequest(Condicion.CON_DETALLES, "  ")) }
        assertEquals(EstadoPrestamo.RETIRADO, servicio.obtener(prestamo.id).estado)
    }

    @Test
    fun `un equipo que vuelve danado se marca en mantencion en el otro servicio`() {
        val prestamo = servicio.reservar(reserva())
        servicio.retirar(prestamo.id)

        servicio.devolver(prestamo.id, DevolucionRequest(Condicion.DANADO, "Pantalla trizada"))

        assertEquals(listOf(1L), catalogo.enMantencionPedida)
    }

    @Test
    fun `un equipo que vuelve en buen estado no se marca en mantencion`() {
        val prestamo = servicio.reservar(reserva())
        servicio.retirar(prestamo.id)

        servicio.devolver(prestamo.id, DevolucionRequest(Condicion.BUENO, ""))

        assertTrue(catalogo.enMantencionPedida.isEmpty())
    }

    @Test
    fun `se puede listar todo o filtrar por equipo y por docente`() {
        servicio.reservar(reserva(bloque = 1, bloqueFin = 1))
        catalogo.equipos[4] = EquipoInfo(4, "TB-001", enMantencion = false, activo = true)
        servicio.reservar(reserva(equipoId = 4, bloque = 2, bloqueFin = 2))

        assertEquals(2, servicio.listar(null, null).size)
        assertEquals(1, servicio.listar(4L, null).size)
        assertEquals(2, servicio.listar(null, "CAROLINA.munoz@colegio.cl").size)
        assertTrue(servicio.listar(null, "otra@colegio.cl").isEmpty())
    }

    @Test
    fun `consultar un prestamo inexistente da no encontrado`() {
        assertThrows(NoEncontradoException::class.java) { servicio.obtener(9999) }
        assertNull(repositorio.findById(9999).orElse(null))
    }
}

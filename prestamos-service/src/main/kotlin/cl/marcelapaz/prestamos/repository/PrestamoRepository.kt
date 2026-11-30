package cl.marcelapaz.prestamos.repository

import cl.marcelapaz.prestamos.model.EstadoPrestamo
import cl.marcelapaz.prestamos.model.Prestamo
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.LocalDate

interface PrestamoRepository : JpaRepository<Prestamo, Long> {

    fun findByEquipoIdOrderByFechaDescBloqueDesc(equipoId: Long): List<Prestamo>

    fun findByDocenteCorreoIgnoreCaseOrderByFechaDescBloqueDesc(correo: String): List<Prestamo>

    fun existsByEquipoIdAndEstado(equipoId: Long, estado: EstadoPrestamo): Boolean

    /**
     * Cuenta las reservas o préstamos activos del equipo que se cruzan con el rango pedido:
     * empiezan antes de que el rango termine y terminan después de que empiece.
     */
    @Query(
        """
        select count(p) from Prestamo p
        where p.equipoId = :equipoId and p.fecha = :fecha
          and p.bloque <= :hasta and p.bloqueFin >= :desde
          and p.estado in (cl.marcelapaz.prestamos.model.EstadoPrestamo.RESERVADO,
                           cl.marcelapaz.prestamos.model.EstadoPrestamo.RETIRADO)
        """
    )
    fun contarConflictos(equipoId: Long, fecha: LocalDate, desde: Int, hasta: Int): Long
}

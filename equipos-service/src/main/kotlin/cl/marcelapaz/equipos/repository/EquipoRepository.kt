package cl.marcelapaz.equipos.repository

import cl.marcelapaz.equipos.model.Equipo
import org.springframework.data.jpa.repository.JpaRepository

/** Spring Data genera la implementación: solo se declaran las consultas que hacen falta. */
interface EquipoRepository : JpaRepository<Equipo, Long> {
    fun findByActivoTrue(): List<Equipo>

    fun existsByCodigo(codigo: String): Boolean

    fun existsByCodigoAndIdNot(codigo: String, id: Long): Boolean
}

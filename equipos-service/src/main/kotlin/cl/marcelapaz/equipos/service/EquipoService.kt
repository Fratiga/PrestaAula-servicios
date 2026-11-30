package cl.marcelapaz.equipos.service

import cl.marcelapaz.equipos.dto.EquipoRequest
import cl.marcelapaz.equipos.model.Equipo
import cl.marcelapaz.equipos.repository.EquipoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

class NoEncontradoException(mensaje: String) : RuntimeException(mensaje)

class ConflictoException(mensaje: String) : RuntimeException(mensaje)

/** Reglas del inventario. El controlador solo recibe la petición y delega aquí. */
@Service
@Transactional
class EquipoService(private val repositorio: EquipoRepository) {

    @Transactional(readOnly = true)
    fun listar(soloActivos: Boolean): List<Equipo> =
        if (soloActivos) repositorio.findByActivoTrue() else repositorio.findAll()

    @Transactional(readOnly = true)
    fun obtener(id: Long): Equipo =
        repositorio.findById(id).orElseThrow { NoEncontradoException("No existe el equipo $id") }

    fun crear(datos: EquipoRequest): Equipo {
        val codigo = datos.codigo.orEmpty().trim()
        if (repositorio.existsByCodigo(codigo)) throw ConflictoException("Ya existe un equipo con el código $codigo")
        return repositorio.save(
            Equipo(
                tipo = datos.tipo!!,
                marca = datos.marca.orEmpty().trim(),
                modelo = datos.modelo.orEmpty().trim(),
                codigo = codigo,
                observaciones = datos.observaciones.orEmpty().trim()
            )
        )
    }

    fun actualizar(id: Long, datos: EquipoRequest): Equipo {
        val equipo = obtener(id)
        val codigo = datos.codigo.orEmpty().trim()
        if (repositorio.existsByCodigoAndIdNot(codigo, id)) {
            throw ConflictoException("Ya existe otro equipo con el código $codigo")
        }
        equipo.tipo = datos.tipo!!
        equipo.marca = datos.marca.orEmpty().trim()
        equipo.modelo = datos.modelo.orEmpty().trim()
        equipo.codigo = codigo
        equipo.observaciones = datos.observaciones.orEmpty().trim()
        return repositorio.save(equipo)
    }

    fun cambiarMantencion(id: Long, enMantencion: Boolean): Equipo {
        val equipo = obtener(id)
        if (!equipo.activo) throw ConflictoException("El equipo ${equipo.codigo} está dado de baja")
        equipo.enMantencion = enMantencion
        return repositorio.save(equipo)
    }

    /** No borra la fila: marca el equipo como inactivo para que el historial de préstamos siga completo. */
    fun darDeBaja(id: Long) {
        val equipo = obtener(id)
        equipo.activo = false
        equipo.enMantencion = false
        repositorio.save(equipo)
    }
}

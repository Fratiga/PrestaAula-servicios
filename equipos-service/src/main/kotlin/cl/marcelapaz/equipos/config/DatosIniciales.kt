package cl.marcelapaz.equipos.config

import cl.marcelapaz.equipos.model.Equipo
import cl.marcelapaz.equipos.model.TipoEquipo
import cl.marcelapaz.equipos.repository.EquipoRepository
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component

/**
 * Carga el inventario de ejemplo la primera vez que el servicio arranca con la base vacía.
 * El orden importa: los ids 1 a 11 coinciden con los de los datos de ejemplo de la app.
 */
@Component
class DatosIniciales(private val repositorio: EquipoRepository) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (repositorio.count() > 0) return
        val inventario = listOf(
            Equipo(tipo = TipoEquipo.NOTEBOOK, marca = "Lenovo", modelo = "ThinkPad E14", codigo = "NB-001"),
            Equipo(tipo = TipoEquipo.NOTEBOOK, marca = "HP", modelo = "ProBook 450", codigo = "NB-002"),
            // El notebook NB-003 quedó dañado en su último préstamo: está en mantención.
            Equipo(tipo = TipoEquipo.NOTEBOOK, marca = "Dell", modelo = "Latitude 3420", codigo = "NB-003", enMantencion = true),
            Equipo(tipo = TipoEquipo.NOTEBOOK, marca = "Acer", modelo = "Aspire 5", codigo = "NB-004"),
            Equipo(tipo = TipoEquipo.TABLET, marca = "Samsung", modelo = "Galaxy Tab A8", codigo = "TB-001"),
            Equipo(tipo = TipoEquipo.TABLET, marca = "Lenovo", modelo = "Tab M10", codigo = "TB-002"),
            Equipo(tipo = TipoEquipo.PROYECTOR, marca = "Epson", modelo = "X41", codigo = "PY-001"),
            Equipo(tipo = TipoEquipo.PROYECTOR, marca = "BenQ", modelo = "MS535", codigo = "PY-002"),
            Equipo(tipo = TipoEquipo.CABLE_HDMI, marca = "Ugreen", modelo = "5 metros", codigo = "HD-001"),
            Equipo(tipo = TipoEquipo.CABLE_HDMI, marca = "Ugreen", modelo = "3 metros", codigo = "HD-002"),
            Equipo(tipo = TipoEquipo.OTRO, marca = "Logitech", modelo = "Parlante Z313", codigo = "OT-001")
        )
        repositorio.saveAll(inventario)
    }
}

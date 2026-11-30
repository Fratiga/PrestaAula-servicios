package cl.marcelapaz.equipos.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

enum class TipoEquipo { NOTEBOOK, TABLET, PROYECTOR, CABLE_HDMI, OTRO }

/** Un equipo del inventario del CRA. Se guarda en la tabla "equipos". */
@Entity
@Table(name = "equipos")
class Equipo(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @Enumerated(EnumType.STRING)
    var tipo: TipoEquipo,

    var marca: String,

    var modelo: String = "",

    // El código es único: no puede haber dos equipos con el mismo (por ejemplo NB-001).
    @Column(unique = true)
    var codigo: String,

    var enMantencion: Boolean = false,

    // Dar de baja no borra la fila: se marca como inactivo para conservar el historial.
    var activo: Boolean = true,

    var observaciones: String = "",

    var fechaAlta: Long = System.currentTimeMillis()
)

package cl.marcelapaz.prestamos.model

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.LocalDate

enum class EstadoPrestamo {
    RESERVADO, RETIRADO, DEVUELTO, CANCELADO;

    /** Reservado o retirado: el equipo está comprometido y no se puede reservar de nuevo en ese horario. */
    val estaActivo: Boolean get() = this == RESERVADO || this == RETIRADO
}

enum class Condicion { BUENO, CON_DETALLES, DANADO }

/**
 * Una reserva o préstamo de un equipo. Ocupa uno o más bloques consecutivos de un mismo día
 * (de [bloque] a [bloqueFin], ambos incluidos). Se guarda en la tabla "prestamos".
 */
@Entity
@Table(name = "prestamos", indexes = [Index(columnList = "equipoId, fecha, bloque")])
class Prestamo(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    // Id del equipo en el microservicio de equipos (cada servicio tiene su propia base de datos).
    var equipoId: Long,

    var docenteNombre: String,

    var docenteCorreo: String = "",

    var curso: String,

    var fecha: LocalDate,

    var bloque: Int,

    var bloqueFin: Int = bloque,

    @Enumerated(EnumType.STRING)
    var estado: EstadoPrestamo = EstadoPrestamo.RESERVADO,

    var creadoEn: Long = System.currentTimeMillis(),

    var retiradoEn: Long? = null,

    var devueltoEn: Long? = null,

    @Enumerated(EnumType.STRING)
    var condicion: Condicion? = null,

    var observaciones: String = ""
)

package cl.marcelapaz.prestamos.client

import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClient

/** Lo que este servicio necesita saber de un equipo; el resto de sus datos vive en el microservicio de equipos. */
data class EquipoInfo(
    val id: Long = 0,
    val codigo: String = "",
    val enMantencion: Boolean = false,
    val activo: Boolean = true
)

class ServicioNoDisponibleException(mensaje: String) : RuntimeException(mensaje)

/** Fuente de información de equipos. Es una interfaz para poder reemplazarla por una falsa en las pruebas. */
interface EquipoCatalogo {
    /** Devuelve el equipo o null si no existe. Lanza [ServicioNoDisponibleException] si el servicio no responde. */
    fun obtener(id: Long): EquipoInfo?

    /** Pide al microservicio de equipos que deje el equipo en mantención. Si no responde, se ignora. */
    fun marcarEnMantencion(id: Long)
}

/** Consulta al microservicio de equipos por HTTP. */
@Component
class EquipoClient(@Value("\${equipos.url}") urlBase: String) : EquipoCatalogo {

    private val cliente = RestClient.create(urlBase)

    override fun obtener(id: Long): EquipoInfo? =
        try {
            cliente.get().uri("/api/equipos/{id}", id).retrieve().body(EquipoInfo::class.java)
        } catch (e: HttpClientErrorException.NotFound) {
            null
        } catch (e: ResourceAccessException) {
            throw ServicioNoDisponibleException("No hay conexión con el servicio de equipos")
        }

    // Es un aviso de cortesía: si falla, la devolución igual debe quedar registrada.
    override fun marcarEnMantencion(id: Long) {
        try {
            cliente.patch()
                .uri("/api/equipos/{id}/mantencion", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(mapOf("enMantencion" to true))
                .retrieve()
                .toBodilessEntity()
        } catch (e: RestClientException) {
            // sin acción
        }
    }
}

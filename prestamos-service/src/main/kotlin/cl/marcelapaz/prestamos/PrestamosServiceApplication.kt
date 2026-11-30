package cl.marcelapaz.prestamos

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class PrestamosServiceApplication

fun main(args: Array<String>) {
	runApplication<PrestamosServiceApplication>(*args)
}

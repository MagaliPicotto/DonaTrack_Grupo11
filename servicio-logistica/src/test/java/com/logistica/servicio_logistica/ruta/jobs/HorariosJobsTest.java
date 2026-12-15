package com.logistica.servicio_logistica.ruta.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

import com.logistica.servicio_logistica.donacionAsignada.jobs.inicializadorCargaDonaciones;

/**
 * Los jobs corren de madrugada y en orden: a las 00:45 se agrupan en entregas las donaciones asignadas el día anterior
 * y a la 01:00 se arman las rutas, que quedan con la fecha del día del reparto.
 */
class HorariosJobsTest {

    private static Scheduled programacion(Class<?> clase, String metodo) throws NoSuchMethodException {
        return clase.getMethod(metodo).getAnnotation(Scheduled.class);
    }

    @Test
    void primeroSeAgrupanLasEntregasYDespuesSeArmanLasRutas() throws NoSuchMethodException {
        Scheduled entregas = programacion(inicializadorCargaDonaciones.class, "ejecutarCargaDonaciones");
        Scheduled rutas = programacion(InicializadorParaGenerador.class, "ejecutarGeneracionDeRutas");
        assertEquals("0 45 0 * * *", entregas.cron());
        assertEquals("0 0 1 * * *", rutas.cron());
        assertEquals("America/Argentina/Buenos_Aires", entregas.zone());
        assertEquals("America/Argentina/Buenos_Aires", rutas.zone());
    }
}

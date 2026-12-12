package procesador;

import comun.Constantes;
import comun.LoggerUtil;
import comun.Transferencia;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

// Tarea Runnable que ejecuta cada hilo del pool
public class TareaProcesadorTransferencias implements Runnable {

    private static final Logger LOGGER = LoggerUtil.obtenerLogger(TareaProcesadorTransferencias.class.getName());

    private final GestorCompartido gestor;
    private final EstadisticasHilo estadisticas;

    /**
     * Construye una tarea procesadora vinculada al monitor compartido y a sus estadísticas.
     *
     * @param gestor       Monitor sincronizado que administra las transferencias y el saldo.
     * @param estadisticas Registro de métricas individuales de este hilo trabajador.
     */
    public TareaProcesadorTransferencias(GestorCompartido gestor, EstadisticasHilo estadisticas) {
        this.gestor = gestor;
        this.estadisticas = estadisticas;
    }

    @Override
    public void run() {
        LOGGER.info("Iniciando ejecución del procesador (hilo " + estadisticas.getIdProcesador() + ").");
        try {
            Transferencia transferencia;
            while ((transferencia = gestor.obtenerSiguienteTransferencia()) != null) {
                boolean esInterna = transferencia.esInterna();

                // Las transferencias internas tardan 1 segundo en validarse
                if (esInterna) {
                    Thread.sleep(Constantes.RETARDO_VALIDACION_INTERNA_MS);
                }

                gestor.ejecutarPagoYRegistrar(transferencia, esInterna, estadisticas);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Hilo procesador " + estadisticas.getIdProcesador() + " interrumpido.", e);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error de E/S en el hilo procesador " + estadisticas.getIdProcesador(), e);
        }
        LOGGER.info("Finalizado el procesador (hilo " + estadisticas.getIdProcesador() + ").");
    }
}

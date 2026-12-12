package procesador;

import comun.LoggerUtil;
import comun.Transferencia;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/* Monitor compartido sincronizado exclusivamente mediante la palabra reservada synchronized.
 * Garantiza que cada transferencia se procese una única vez, protege la actualización atómica
 * del saldo bancario de la empresa y coordina la escritura segura en los tres ficheros de salida.
 */
public class GestorCompartido {

    private static final Logger LOGGER = LoggerUtil.obtenerLogger(GestorCompartido.class.getName());

    private final List<Transferencia> transferenciasPendientes;

    private final double saldoInicial;
    private double saldoActual;

    private final BufferedWriter writerInternas;
    private final BufferedWriter writerExternas;
    private final BufferedWriter writerSinSaldo;
    private final String delimitador;

    private int totalProcesadas;
    private int totalInternas;
    private int totalExternas;
    private int totalSinSaldo;
    private int totalPagadas;
    private double importeTotalProcesado;
    private double importeTotalPagado;

    public GestorCompartido(List<Transferencia> transferencias,
                            double saldoInicial,
                            File directorioSalida,
                            String nombreInternas,
                            String nombreExternas,
                            String nombreSinSaldo,
                            String delimitador) throws IOException {
        this.transferenciasPendientes = new LinkedList<>(transferencias);
        this.saldoInicial = saldoInicial;
        this.saldoActual = saldoInicial;
        this.delimitador = delimitador;

        File fInternas = new File(directorioSalida, nombreInternas);
        File fExternas = new File(directorioSalida, nombreExternas);
        File fSinSaldo = new File(directorioSalida, nombreSinSaldo);

        this.writerInternas = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(fInternas), StandardCharsets.UTF_8));
        this.writerExternas = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(fExternas), StandardCharsets.UTF_8));
        this.writerSinSaldo = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(fSinSaldo), StandardCharsets.UTF_8));
    }

    /**
     * Extrae y elimina en exclusión mutua la siguiente transferencia pendiente de procesar.
     *
     * @return Siguiente Transferencia disponible, o null si ya no quedan pendientes.
     */
    public synchronized Transferencia obtenerSiguienteTransferencia() {
        if (transferenciasPendientes.isEmpty()) {
            return null;
        }
        return transferenciasPendientes.remove(0);
    }

    /**
     * Evalúa de forma atómica si existe saldo suficiente, descuenta el importe, escribe la
     * transferencia en el fichero correspondiente y actualiza contadores globales y por hilo.
     *
     * @param transferencia Orden de transferencia procesada.
     * @param esInterna     true si es interna ('1...'), false si es externa ('2...').
     * @param statsHilo     Objeto de estadísticas del hilo que procesa esta orden.
     * @throws IOException Si ocurre un error de escritura en los ficheros de salida.
     */
    public synchronized void ejecutarPagoYRegistrar(Transferencia transferencia,
                                                    boolean esInterna,
                                                    EstadisticasHilo statsHilo) throws IOException {
        double importe = transferencia.getImporte();
        totalProcesadas++;
        if (esInterna) {
            totalInternas++;
        } else {
            totalExternas++;
        }
        importeTotalProcesado = redondear2Decimales(importeTotalProcesado + importe);

        String lineaSalida = transferencia.aLineaCsv(delimitador);
        boolean pagada;

        if (saldoActual >= importe) {
            saldoActual = redondear2Decimales(saldoActual - importe);
            pagada = true;
            totalPagadas++;
            importeTotalPagado = redondear2Decimales(importeTotalPagado + importe);

            if (esInterna) {
                writerInternas.write(lineaSalida);
                writerInternas.newLine();
            } else {
                writerExternas.write(lineaSalida);
                writerExternas.newLine();
            }
        } else {
            pagada = false;
            totalSinSaldo++;
            writerSinSaldo.write(lineaSalida);
            writerSinSaldo.newLine();
        }

        statsHilo.registrarTransferencia(esInterna, pagada, importe);
    }

    //Vacía los buffers y cierra de forma segura los tres ficheros de salida.
    public synchronized void cerrarFicheros() {
        cerrarSilenciosamente(writerInternas, "transferencias internas");
        cerrarSilenciosamente(writerExternas, "transferencias externas");
        cerrarSilenciosamente(writerSinSaldo, "transferencias sin saldo");
    }

    /**
     * Cierra un BufferedWriter individual registrando cualquier incidencia en el log.
     *
     * @param writer      Flujo de salida a cerrar.
     * @param descripcion Nombre descriptivo del fichero para trazas.
     */
    private void cerrarSilenciosamente(BufferedWriter writer, String descripcion) {
        if (writer != null) {
            try {
                writer.flush();
                writer.close();
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "Error al cerrar el fichero de " + descripcion, e);
            }
        }
    }

    /**
     * Redondea un valor monetario a dos decimales evitando errores de coma flotante.
     *
     * @param valor Cantidad numérica a redondear.
     * @return Cantidad redondeada a 2 decimales.
     */
    private double redondear2Decimales(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    /**
     * Construye el bloque de texto con el resumen global del procesamiento.
     *
     * @return Cadena formateada con saldo inicial, contadores, importes y saldo final.
     */
    public synchronized String generarResumenGeneral() {
        Locale esLocale = Locale.forLanguageTag("es-ES");
        StringBuilder sb = new StringBuilder();
        sb.append("Resumen del procesamiento general:\n");
        sb.append(String.format(esLocale, "Saldo inicial de la cuenta: %,.2f\n", saldoInicial));
        sb.append("Número de transferencias procesadas: ").append(totalProcesadas).append("\n");
        sb.append("Número de transferencias internas: ").append(totalInternas).append("\n");
        sb.append("Número de transferencias externas: ").append(totalExternas).append("\n");
        sb.append("Número de transferencias sin saldo: ").append(totalSinSaldo).append("\n");
        sb.append("Número de transferencias pagadas: ").append(totalPagadas).append("\n");
        sb.append(String.format(esLocale, "Importe total de las transferencias procesadas: %,.2f\n", importeTotalProcesado));
        sb.append(String.format(esLocale, "Importe total de las transferencias pagadas: %,.2f\n", importeTotalPagado));
        sb.append(String.format(esLocale, "Saldo final de la cuenta: %,.2f\n", saldoActual));
        return sb.toString();
    }
}

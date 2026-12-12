package procesador;

import java.util.Locale;

// Guarda los contadores e importes procesados por cada hilo
public class EstadisticasHilo {

    private final int idProcesador;
    private int numProcesadas;
    private int numInternas;
    private int numExternas;
    private int numSinSaldo;
    private int numPagadas;
    private double importeProcesado;
    private double importePagado;

    public EstadisticasHilo(int idProcesador) {
        this.idProcesador = idProcesador;
    }

    /**
     * Registra de forma sincronizada el resultado de procesar una transferencia.
     *
     * @param esInterna true si es interna, false si es externa.
     * @param pagada    true si había saldo y se pagó, false si quedó sin saldo.
     * @param importe   Importe de la transferencia procesada.
     */
    public synchronized void registrarTransferencia(boolean esInterna, boolean pagada, double importe) {
        numProcesadas++;
        if (esInterna) {
            numInternas++;
        } else {
            numExternas++;
        }

        importeProcesado = Math.round((importeProcesado + importe) * 100.0) / 100.0;

        if (pagada) {
            numPagadas++;
            importePagado = Math.round((importePagado + importe) * 100.0) / 100.0;
        } else {
            numSinSaldo++;
        }
    }

    public synchronized int getIdProcesador() {
        return idProcesador;
    }

    public synchronized int getNumProcesadas() {
        return numProcesadas;
    }

    public synchronized int getNumInternas() {
        return numInternas;
    }

    public synchronized int getNumExternas() {
        return numExternas;
    }

    public synchronized int getNumSinSaldo() {
        return numSinSaldo;
    }

    public synchronized int getNumPagadas() {
        return numPagadas;
    }

    public synchronized double getImporteProcesado() {
        return importeProcesado;
    }

    public synchronized double getImportePagado() {
        return importePagado;
    }

    /**
     * Genera el resumen estadístico formateado para este hilo trabajador.
     *
     * @return Cadena con el desglose completo de operaciones e importes del hilo.
     */
    public synchronized String generarResumenTexto() {
        Locale esLocale = Locale.forLanguageTag("es-ES");
        StringBuilder sb = new StringBuilder();
        sb.append("Resumen del procesamiento del procesador ").append(idProcesador)
          .append(" (hilo ").append(idProcesador).append("):\n");
        sb.append("Número de transferencias procesadas: ").append(numProcesadas).append("\n");
        sb.append("Número de transferencias internas: ").append(numInternas).append("\n");
        sb.append("Número de transferencias externas: ").append(numExternas).append("\n");
        sb.append("Número de transferencias sin saldo: ").append(numSinSaldo).append("\n");
        sb.append("Número de transferencias pagadas: ").append(numPagadas).append("\n");
        sb.append(String.format(esLocale, "Importe de las transferencias procesadas: %,.2f\n", importeProcesado));
        sb.append(String.format(esLocale, "Importe total de las transferencias pagadas: %,.2f\n", importePagado));
        return sb.toString();
    }
}

package comun;

import java.util.Locale;

// Representa una transferencia con cuenta bancaria de 9 dígitos e importe
public class Transferencia {

    private final String cuentaEmpleado;
    private final double importe;

    public Transferencia(String cuentaEmpleado, double importe) {
        this.cuentaEmpleado = cuentaEmpleado;
        this.importe = importe;
    }

    public String getCuentaEmpleado() {
        return cuentaEmpleado;
    }

    public double getImporte() {
        return importe;
    }

    // Es interna si empieza por '1', externa si empieza por '2'
    public boolean esInterna() {
        return cuentaEmpleado != null
                && !cuentaEmpleado.isEmpty()
                && cuentaEmpleado.charAt(0) == Constantes.PREFIJO_CUENTA_INTERNA;
    }

    public String aLineaCsv(String delimitador) {
        return String.format(Locale.US, "%s%s%.2f", cuentaEmpleado, delimitador, importe);
    }

    @Override
    public String toString() {
        return aLineaCsv(Constantes.DEF_DELIMITADOR);
    }
}

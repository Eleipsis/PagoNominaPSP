package comun;

// Constantes generales de configuración, tiempos y códigos de salida
public final class Constantes {

    private Constantes() {
    }

    public static final String CHARSET_UTF8 = "UTF-8";
    public static final String FICHERO_PROPIEDADES = "transferencias.properties";

    // Claves del fichero transferencias.properties
    public static final String PROP_FICHERO_INTERNAS = "fichero.internas";
    public static final String PROP_FICHERO_EXTERNAS = "fichero.externas";
    public static final String PROP_FICHERO_SIN_SALDO = "fichero.sin_saldo";
    public static final String PROP_FICHERO_BLOQUEO = "fichero.bloqueo";
    public static final String PROP_DELIMITADOR = "fichero.delimitador";

    // Valores por defecto
    public static final String DEF_NOMBRE_FICHERO_TRANSFERENCIAS = "transfer_data";
    public static final String DEF_RUTA_FICHERO = "./";
    public static final String DEF_FICHERO_INTERNAS = "transferencias_internas.txt";
    public static final String DEF_FICHERO_EXTERNAS = "transferencias_externas.txt";
    public static final String DEF_FICHERO_SIN_SALDO = "transferencias_sin_saldo.txt";
    public static final String DEF_FICHERO_BLOQUEO = "transferencias.bloqueo";
    public static final String DEF_DELIMITADOR = ";";

    // Formato de cuentas e importes
    public static final char PREFIJO_CUENTA_INTERNA = '1';
    public static final char PREFIJO_CUENTA_EXTERNA = '2';
    public static final int LONGITUD_CUENTA = 9;
    public static final int MIN_RESTO_CUENTA = 10000000;
    public static final int MAX_RESTO_CUENTA = 99999999;

    public static final double MIN_IMPORTE_NOMINA = 1500.00;
    public static final double MAX_IMPORTE_NOMINA = 3000.00;
    public static final double MIN_MULTIPLICADOR_SALDO = 1500.00;
    public static final double MAX_MULTIPLICADOR_SALDO = 2700.00;
    public static final int PROBABILIDAD_ERROR_GENERACION = 30;

    // Tiempos de espera en ms
    public static final int MIN_ESPERA_INICIAL_GEN_MS = 1000;
    public static final int MAX_ESPERA_INICIAL_GEN_MS = 5000;
    public static final long PAUSA_ENTRE_TRANSFERENCIAS_MS = 10L;
    public static final long PAUSA_SONDEO_FICHERO_MS = 1000L;
    public static final long RETARDO_VALIDACION_INTERNA_MS = 1000L;

    public static final String FICHERO_LOG = "psp_nominas.log";

    // Códigos de salida de los procesos
    public static final int EXIT_OK = 0;

    public static final int PRINC_EXIT_ERROR_PROCESAMIENTO = -1;
    public static final int PRINC_EXIT_ERROR_GENERACION = -2;
    public static final int PRINC_EXIT_ERROR_ENTRADA = -3;

    public static final int GEN_EXIT_ERROR_SIMULADO = 1;
    public static final int GEN_EXIT_ERROR_IO = 2;
    public static final int GEN_EXIT_ERROR_PARAMETROS = 3;
    public static final int GEN_EXIT_FICHERO_YA_EXISTE = 4;

    public static final int PROC_EXIT_ERROR_PARAMETROS = 1;
    public static final int PROC_EXIT_ERROR_FORMATO = 2;
    public static final int PROC_EXIT_ERROR_IO = 3;
    public static final int PROC_EXIT_INTERRUMPIDO = 4;
}

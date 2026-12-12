package comun;

import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

// Guarda trazas de ejecución en psp_nominas.log sin ensuciar la salida estándar
public final class LoggerUtil {

    private static FileHandler fileHandler;

    private LoggerUtil() {
    }

    /**
     * Devuelve un Logger configurado en modo append sobre psp_nominas.log.
     *
     * @param nombreClase Nombre cualificado de la clase que registra eventos.
     * @return Objeto Logger listo para registrar trazas.
     */
    public static synchronized Logger obtenerLogger(String nombreClase) {
        Logger logger = Logger.getLogger(nombreClase);
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);

        try {
            if (fileHandler == null) {
                fileHandler = new FileHandler(Constantes.FICHERO_LOG, true);
                fileHandler.setEncoding(Constantes.CHARSET_UTF8);
                fileHandler.setFormatter(new SimpleFormatter());
            }
            if (logger.getHandlers().length == 0) {
                logger.addHandler(fileHandler);
            }
        } catch (IOException e) {
            System.err.println("Aviso: No se pudo inicializar el fichero de log: " + e.getMessage());
        }

        return logger;
    }
}

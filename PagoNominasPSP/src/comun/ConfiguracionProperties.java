package comun;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

// Carga la configuración desde transferencias.properties en UTF-8
public class ConfiguracionProperties {

    private static final Logger LOGGER = LoggerUtil.obtenerLogger(ConfiguracionProperties.class.getName());
    private final Properties propiedades;

    /**
     * 
     * Construye el gestor de configuración cargando las propiedades desde disco o classpath.
     * 
     * @param rutaDirectorio Ruta alternativa donde puede ubicarse transferencias.properties.
     */
    public ConfiguracionProperties(String rutaDirectorio) {
        this.propiedades = new Properties();
        cargarPropiedades(rutaDirectorio);
    }

    /**
     * Busca y lee transferencias.properties en UTF-8 siguiendo orden de prioridad:
     * directorio actual, directorio indicado por el usuario o classpath (src).
     *
     * @param rutaDirectorio Ruta indicada por el usuario para los ficheros de datos.
     */
    private void cargarPropiedades(String rutaDirectorio) {
        File ficheroLocal = new File(Constantes.FICHERO_PROPIEDADES);
        File ficheroEnRuta = (rutaDirectorio != null && !rutaDirectorio.isEmpty())
                ? new File(rutaDirectorio, Constantes.FICHERO_PROPIEDADES)
                : null;

        try {
            if (ficheroLocal.exists() && ficheroLocal.isFile()) {
                try (InputStreamReader reader = new InputStreamReader(
                        new FileInputStream(ficheroLocal), StandardCharsets.UTF_8)) {
                    propiedades.load(reader);
                    LOGGER.info("Propiedades cargadas desde: " + ficheroLocal.getAbsolutePath());
                }
            } else if (ficheroEnRuta != null && ficheroEnRuta.exists() && ficheroEnRuta.isFile()) {
                try (InputStreamReader reader = new InputStreamReader(
                        new FileInputStream(ficheroEnRuta), StandardCharsets.UTF_8)) {
                    propiedades.load(reader);
                    LOGGER.info("Propiedades cargadas desde: " + ficheroEnRuta.getAbsolutePath());
                }
            } else {
                // Si no está en carpeta, buscamos en el classpath (src)
                try (InputStream is = getClass().getClassLoader().getResourceAsStream(Constantes.FICHERO_PROPIEDADES)) {
                    if (is != null) {
                        try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                            propiedades.load(reader);
                            LOGGER.info("Propiedades cargadas desde el classpath.");
                        }
                    } else {
                        LOGGER.warning("No se encontró transferencias.properties; se usarán valores por defecto.");
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error leyendo transferencias.properties; se usarán valores por defecto.", e);
        }
    }

    public String getNombreFicheroInternas() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_INTERNAS, Constantes.DEF_FICHERO_INTERNAS).trim();
    }

    public String getNombreFicheroExternas() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_EXTERNAS, Constantes.DEF_FICHERO_EXTERNAS).trim();
    }

    public String getNombreFicheroSinSaldo() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_SIN_SALDO, Constantes.DEF_FICHERO_SIN_SALDO).trim();
    }

    public String getNombreFicheroBloqueo() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_BLOQUEO, Constantes.DEF_FICHERO_BLOQUEO).trim();
    }

    /**
     * Devuelve el carácter delimitador CSV configurado (';' por defecto).
     *
     * @return Cadena con el delimitador CSV.
     */
    public String getDelimitador() {
        String delim = propiedades.getProperty(Constantes.PROP_DELIMITADOR, Constantes.DEF_DELIMITADOR);
        return (delim == null || delim.isEmpty()) ? Constantes.DEF_DELIMITADOR : delim;
    }
}

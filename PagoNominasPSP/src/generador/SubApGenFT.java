package generador;

import comun.ConfiguracionProperties;
import comun.Constantes;
import comun.LoggerUtil;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import java.util.logging.Logger;

// Sub-aplicación que genera el fichero de transferencias usando un fichero de bloqueo
public class SubApGenFT {

    private static final Logger LOGGER = LoggerUtil.obtenerLogger(SubApGenFT.class.getName());

    public static void main(String[] args) {
        LOGGER.info("Iniciando SubApGenFT...");

        String ruta;
        String nombreFichero;
        int numTransferencias;

        try {
            BufferedReader lectorEntrada = new BufferedReader(
                    new InputStreamReader(System.in, StandardCharsets.UTF_8));

            System.out.print("Ruta del fichero de transferencias [./]: ");
            ruta = lectorEntrada.readLine();
            if (ruta == null || ruta.trim().isEmpty()) {
                ruta = Constantes.DEF_RUTA_FICHERO;
            } else {
                ruta = ruta.trim();
            }

            System.out.print("Nombre del fichero de transferencias [transfer_data]: ");
            nombreFichero = lectorEntrada.readLine();
            if (nombreFichero == null || nombreFichero.trim().isEmpty()) {
                nombreFichero = Constantes.DEF_NOMBRE_FICHERO_TRANSFERENCIAS;
            } else {
                nombreFichero = nombreFichero.trim();
            }

            System.out.print("Número de transferencias a generar: ");
            String numStr = lectorEntrada.readLine();
            if (numStr == null || numStr.trim().isEmpty()) {
                LOGGER.severe("No se recibió el número de transferencias.");
                System.err.println("Error: Debe indicar un número de transferencias válido.");
                System.exit(Constantes.GEN_EXIT_ERROR_PARAMETROS);
                return;
            }

            numTransferencias = Integer.parseInt(numStr.trim());
            if (numTransferencias <= 0) {
                LOGGER.severe("Número de transferencias no válido (<= 0): " + numTransferencias);
                System.err.println("Error: El número de transferencias debe ser mayor que 0.");
                System.exit(Constantes.GEN_EXIT_ERROR_PARAMETROS);
                return;
            }

        } catch (NumberFormatException e) {
            LOGGER.log(Level.SEVERE, "Formato numérico inválido en el número de transferencias.", e);
            System.err.println("Error: El número de transferencias debe ser un número entero.");
            System.exit(Constantes.GEN_EXIT_ERROR_PARAMETROS);
            return;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error leyendo parámetros desde la entrada estándar.", e);
            System.exit(Constantes.GEN_EXIT_ERROR_IO);
            return;
        }

        // Espera aleatoria inicial entre 1 y 5 segundos
        int esperaInicialMs = ThreadLocalRandom.current().nextInt(
                Constantes.MIN_ESPERA_INICIAL_GEN_MS,
                Constantes.MAX_ESPERA_INICIAL_GEN_MS + 1);
        LOGGER.info("Esperando tiempo aleatorio inicial de " + esperaInicialMs + " ms...");
        try {
            Thread.sleep(esperaInicialMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.SEVERE, "SubApGenFT interrumpida durante la espera inicial.", e);
            System.exit(Constantes.GEN_EXIT_ERROR_IO);
            return;
        }

        // Simulación de fallo con 30% de probabilidad (1..30)
        int tiradaAleatoria = ThreadLocalRandom.current().nextInt(1, 101);
        LOGGER.info("Resultado simulación generación (1..100): " + tiradaAleatoria);
        if (tiradaAleatoria <= Constantes.PROBABILIDAD_ERROR_GENERACION) {
            LOGGER.warning("Fallo simulado en la generación del fichero de transferencias (<= 30).");
            System.err.println("Error simulado al generar el fichero de transferencias (probabilidad 30%).");
            System.exit(Constantes.GEN_EXIT_ERROR_SIMULADO);
            return;
        }

        ConfiguracionProperties config = new ConfiguracionProperties(ruta);
        String delimitador = config.getDelimitador();
        String nombreBloqueo = config.getNombreFicheroBloqueo();

        File directorio = new File(ruta);
        if (!directorio.exists() && !directorio.mkdirs()) {
            LOGGER.severe("No se pudo crear o acceder al directorio destino: " + directorio.getAbsolutePath());
            System.exit(Constantes.GEN_EXIT_ERROR_IO);
            return;
        }

        File ficheroTransferencias = new File(directorio, nombreFichero);
        File ficheroBloqueo = new File(directorio, nombreBloqueo);

        if (ficheroTransferencias.exists()) {
            LOGGER.warning("El fichero de transferencias ya existe y no se sobrescribirá: "
                    + ficheroTransferencias.getAbsolutePath());
            System.err.println("Aviso: El fichero de transferencias ya existe en " + ficheroTransferencias.getPath());
            System.exit(Constantes.GEN_EXIT_FICHERO_YA_EXISTE);
            return;
        }

        try {
            // Creamos el fichero de bloqueo mientras escribimos los datos
            boolean bloqueoCreado = ficheroBloqueo.createNewFile();
            LOGGER.info("Fichero de bloqueo creado: " + ficheroBloqueo.getAbsolutePath() + " (" + bloqueoCreado + ")");

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(ficheroTransferencias), StandardCharsets.UTF_8))) {

                for (int i = 0; i < numTransferencias; i++) {
                    String linea = generarLineaTransferencia(delimitador);
                    writer.write(linea);
                    writer.newLine();

                    if (i < numTransferencias - 1) {
                        Thread.sleep(Constantes.PAUSA_ENTRE_TRANSFERENCIAS_MS);
                    }
                }
                writer.flush();
            }

            LOGGER.info("Fichero de transferencias generado correctamente con "
                    + numTransferencias + " registros en " + ficheroTransferencias.getAbsolutePath());
            System.out.println("Fichero generado correctamente: " + ficheroTransferencias.getPath());

        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            LOGGER.log(Level.SEVERE, "Error de E/S durante la creación del fichero de transferencias.", e);
            System.err.println("Error de entrada/salida al generar el fichero: " + e.getMessage());
            if (ficheroTransferencias.exists()) {
                ficheroTransferencias.delete();
            }
            System.exit(Constantes.GEN_EXIT_ERROR_IO);
            return;
        } finally {
            // Borramos siempre el fichero de bloqueo al terminar
            if (ficheroBloqueo.exists()) {
                boolean eliminado = ficheroBloqueo.delete();
                LOGGER.info("Fichero de bloqueo eliminado: " + eliminado);
            }
        }

        System.exit(Constantes.EXIT_OK);
    }

    /**
     * Genera una línea aleatoria en formato CSV con cuenta bancaria de 9 dígitos
     * (empezando por 1 o 2 y resto entre 10000000 y 99999999) e importe entre 1500.00 y 3000.00.
     *
     * @param delimitador Carácter separador configurado (por defecto ";").
     * @return Línea formateada lista para escribir en el fichero de transferencias.
     */
    private static String generarLineaTransferencia(String delimitador) {
        int primerDigito = ThreadLocalRandom.current().nextBoolean() ? 1 : 2;
        int restoDigitos = ThreadLocalRandom.current().nextInt(
                Constantes.MIN_RESTO_CUENTA,
                Constantes.MAX_RESTO_CUENTA + 1);
        String cuenta = primerDigito + String.valueOf(restoDigitos);

        double importeBruto = ThreadLocalRandom.current().nextDouble(
                Constantes.MIN_IMPORTE_NOMINA,
                Constantes.MAX_IMPORTE_NOMINA + 0.001);
        double importeRedondeado = Math.round(importeBruto * 100.0) / 100.0;

        return String.format(Locale.US, "%s%s%.2f", cuenta, delimitador, importeRedondeado);
    }
}
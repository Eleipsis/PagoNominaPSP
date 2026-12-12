package principal;

import comun.Constantes;
import comun.LoggerUtil;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Aplicación principal (ApPrinc) que actúa como proceso padre orquestador del sistema.
 * Solicita al usuario los parámetros de ejecución (aplicando valores por defecto si pulsa Intro),
 * arranca en primer lugar SubApProcFT pasándole argumentos y, si el fichero no existe, arranca
 * SubApGenFT comunicándose por stdin en UTF-8. Controla fallos deteniendo al procesador si falla
 * la generación y muestra al usuario toda la salida del procesamiento.
 *
 * Parámetros / Entradas: Lee desde consola (System.in) nombre del fichero, ruta, nº transferencias y nº hilos.
 * Salidas que produce: Muestra por consola el progreso y los informes finales, y devuelve exit code
 *   (0 correcto, -1 error procesamiento, -2 error generación, -3 error entrada usuario).
 */
public class ApPrinc {

    private static final Logger LOGGER = LoggerUtil.obtenerLogger(ApPrinc.class.getName());

    public static void main(String[] args) {
        LOGGER.info("Iniciando aplicación principal ApPrinc...");

        Scanner scanner = new Scanner(System.in, Constantes.CHARSET_UTF8);

        // Pedimos los parámetros por consola (si pulsa Intro se usan valores por defecto)
        System.out.print("Nombre del fichero de transferencias que se va a generar: ");
        String nombreFichero = scanner.nextLine().trim();
        if (nombreFichero.isEmpty()) {
            nombreFichero = Constantes.DEF_NOMBRE_FICHERO_TRANSFERENCIAS;
        }

        System.out.print("Ubicación donde se creará: ");
        String rutaFichero = scanner.nextLine().trim();
        if (rutaFichero.isEmpty()) {
            rutaFichero = Constantes.DEF_RUTA_FICHERO;
        }

        int numTransferencias;
        int numHilos;
        try {
            System.out.print("Número de transferencias a generar: ");
            numTransferencias = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Número de hilos que procesarán el fichero: ");
            numHilos = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            scanner.close();
            LOGGER.log(Level.WARNING, "Entrada numérica inválida del usuario.", e);
            System.out.println("\nError: Debe introducir valores numéricos enteros para transferencias e hilos.");
            System.exit(Constantes.PRINC_EXIT_ERROR_ENTRADA);
            return;
        }
        scanner.close();

        System.out.println();

        String javaBin = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        String classPath = System.getProperty("java.class.path");

        Process procesoProc = null;
        Process procesoGen = null;

        try {
            // 1. Lanzamos primero SubApProcFT pasándole sus parámetros como argumentos
            ProcessBuilder pbProc = new ProcessBuilder(
                    javaBin,
                    "-Dfile.encoding=UTF-8",
                    "-Dstdout.encoding=UTF-8",
                    "-Dstderr.encoding=UTF-8",
                    "-cp",
                    classPath,
                    "procesador.SubApProcFT",
                    rutaFichero,
                    nombreFichero,
                    String.valueOf(numTransferencias),
                    String.valueOf(numHilos)
            );
            pbProc.redirectErrorStream(true);

            LOGGER.info("Lanzando subproceso SubApProcFT...");
            procesoProc = pbProc.start();

            Thread.sleep(1000);
            if (!procesoProc.isAlive() && procesoProc.exitValue() != Constantes.EXIT_OK) {
                imprimirSalidaProceso(procesoProc);
                LOGGER.severe("SubApProcFT finalizó prematuramente con código: " + procesoProc.exitValue());
                System.exit(Constantes.PRINC_EXIT_ERROR_PROCESAMIENTO);
                return;
            }

            // 2. Si el fichero aún no existe, lanzamos SubApGenFT y le pasamos datos por stdin
            File ficheroObjetivo = new File(rutaFichero, nombreFichero);
            if (!ficheroObjetivo.exists()) {
                ProcessBuilder pbGen = new ProcessBuilder(
                        javaBin,
                        "-Dfile.encoding=UTF-8",
                        "-Dstdout.encoding=UTF-8",
                        "-Dstderr.encoding=UTF-8",
                        "-cp",
                        classPath,
                        "generador.SubApGenFT"
                );
                pbGen.redirectErrorStream(true);

                LOGGER.info("El fichero no existe aún. Lanzando subproceso SubApGenFT...");
                procesoGen = pbGen.start();

                try (PrintWriter haciaGenerador = new PrintWriter(
                        new BufferedWriter(
                                new OutputStreamWriter(procesoGen.getOutputStream(), StandardCharsets.UTF_8)),
                        true)) {
                    haciaGenerador.println(rutaFichero);
                    haciaGenerador.println(nombreFichero);
                    haciaGenerador.println(numTransferencias);
                }

                int codigoSalidaGen = procesoGen.waitFor();
                LOGGER.info("SubApGenFT finalizó con código de salida: " + codigoSalidaGen);

                // Si falla el generador, detenemos el procesador e informamos
                if (codigoSalidaGen != Constantes.EXIT_OK) {
                    LOGGER.warning("Fallo en SubApGenFT (código " + codigoSalidaGen + "). Deteniendo SubApProcFT...");
                    if (procesoProc.isAlive()) {
                        procesoProc.destroyForcibly();
                    }
                    System.out.println("Esperando a que llegue el fichero de transferencias...");
                    System.out.println("Error al generar el fichero de transferencias");
                    System.exit(Constantes.PRINC_EXIT_ERROR_GENERACION);
                    return;
                }
            } else {
                LOGGER.info("El fichero de transferencias ya existía previamente: " + ficheroObjetivo.getAbsolutePath());
            }

            // 3. Mostramos por pantalla la salida del procesador hasta que acabe
            imprimirSalidaProceso(procesoProc);

            int codigoSalidaProc = procesoProc.waitFor();
            LOGGER.info("SubApProcFT finalizó con código de salida: " + codigoSalidaProc);

            if (codigoSalidaProc != Constantes.EXIT_OK) {
                System.exit(Constantes.PRINC_EXIT_ERROR_PROCESAMIENTO);
                return;
            }

            System.exit(Constantes.EXIT_OK);

        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error de E/S al lanzar o comunicar con los subprocesos.", e);
            if (procesoProc != null && procesoProc.isAlive()) {
                procesoProc.destroyForcibly();
            }
            if (procesoGen != null && procesoGen.isAlive()) {
                procesoGen.destroyForcibly();
            }
            System.out.println("Error crítico de ejecución de procesos: " + e.getMessage());
            System.exit(Constantes.PRINC_EXIT_ERROR_PROCESAMIENTO);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.SEVERE, "ApPrinc interrumpida durante la espera de subprocesos.", e);
            if (procesoProc != null && procesoProc.isAlive()) {
                procesoProc.destroyForcibly();
            }
            System.exit(Constantes.PRINC_EXIT_ERROR_PROCESAMIENTO);
        }
    }

    /**
     * Lee línea a línea el flujo de salida estándar del subproceso indicado en UTF-8
     * y lo imprime por la consola de la aplicación principal.
     *
     * @param proceso Subproceso activo del que se desea leer la salida.
     * @throws IOException Si se produce un error leyendo el flujo del proceso.
     */
    private static void imprimirSalidaProceso(Process proceso) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                System.out.println(linea);
            }
        }
    }
}
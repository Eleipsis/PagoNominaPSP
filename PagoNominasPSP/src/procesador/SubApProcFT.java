package procesador;

import comun.ConfiguracionProperties;
import comun.Constantes;
import comun.LoggerUtil;
import comun.Transferencia;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

// Sub-aplicación que espera el fichero sin bloqueo y procesa las transferencias con hilos
public class SubApProcFT {

    private static final Logger LOGGER = LoggerUtil.obtenerLogger(SubApProcFT.class.getName());

    public static void main(String[] args) {
        LOGGER.info("Iniciando SubApProcFT...");

        String ruta;
        String nombreFichero;
        int numTransferencias;
        int numHilos;

        try {
            if (args.length >= 4) {
                ruta = args[0].trim();
                nombreFichero = args[1].trim();
                numTransferencias = Integer.parseInt(args[2].trim());
                numHilos = Integer.parseInt(args[3].trim());
            } else {
                // Si se ejecuta de forma aislada, pedimos los datos por consola
                Scanner sc = new Scanner(System.in, Constantes.CHARSET_UTF8);

                System.out.print("Ruta al fichero de datos [./]: ");
                ruta = sc.hasNextLine() ? sc.nextLine().trim() : "";
                if (ruta.isEmpty()) {
                    ruta = Constantes.DEF_RUTA_FICHERO;
                }

                System.out.print("Nombre del fichero de transferencias [transfer_data]: ");
                nombreFichero = sc.hasNextLine() ? sc.nextLine().trim() : "";
                if (nombreFichero.isEmpty()) {
                    nombreFichero = Constantes.DEF_NOMBRE_FICHERO_TRANSFERENCIAS;
                }

                System.out.print("Número de transferencias a procesar (líneas que tiene el fichero): ");
                numTransferencias = Integer.parseInt(sc.nextLine().trim());

                System.out.print("Número de hilos procesadores: ");
                numHilos = Integer.parseInt(sc.nextLine().trim());
                sc.close();
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error al leer los parámetros de entrada en SubApProcFT.", e);
            System.out.println("Error: Parámetros de entrada no válidos.");
            System.exit(Constantes.PROC_EXIT_ERROR_PARAMETROS);
            return;
        }

        if (numTransferencias <= 0 || numHilos <= 0) {
            LOGGER.severe("Parámetros no válidos: transferencias=" + numTransferencias + ", hilos=" + numHilos);
            System.out.println("Error: Tanto el número de transferencias como el número de hilos deben ser mayores que 0.");
            System.exit(Constantes.PROC_EXIT_ERROR_PARAMETROS);
            return;
        }

        ConfiguracionProperties config = new ConfiguracionProperties(ruta);
        String delimitador = config.getDelimitador();
        String nombreBloqueo = config.getNombreFicheroBloqueo();

        File directorio = new File(ruta);
        File ficheroTransferencias = new File(directorio, nombreFichero);
        File ficheroBloqueo = new File(directorio, nombreBloqueo);

        // Esperamos hasta que exista el fichero de transferencias y no esté el de bloqueo
        System.out.println("Esperando a que llegue el fichero de transferencias...");
        LOGGER.info("Esperando disponibilidad de " + ficheroTransferencias.getAbsolutePath()
                + " (sin bloqueo " + ficheroBloqueo.getAbsolutePath() + ")");

        try {
            while (!ficheroTransferencias.exists() || ficheroBloqueo.exists()) {
                Thread.sleep(Constantes.PAUSA_SONDEO_FICHERO_MS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "SubApProcFT interrumpida mientras esperaba el fichero.", e);
            System.exit(Constantes.PROC_EXIT_INTERRUMPIDO);
            return;
        }

        System.out.println("Ya llegó el fichero de transferencias...");
        System.out.println("Procesando el fichero de transferencias...");

        List<Transferencia> listaTransferencias;
        try {
            listaTransferencias = leerYValidarFichero(ficheroTransferencias, delimitador);
        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.WARNING, "Formato erróneo en el fichero de transferencias: " + e.getMessage());
            System.out.println("Procesado el fichero de transferencias\n");
            System.out.println("El fichero de transferencias tiene un formato erróneo");
            System.exit(Constantes.PROC_EXIT_ERROR_FORMATO);
            return;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error de E/S leyendo el fichero de transferencias.", e);
            System.out.println("Error de lectura al acceder al fichero de transferencias.");
            System.exit(Constantes.PROC_EXIT_ERROR_IO);
            return;
        }

        // Calculamos el saldo inicial aleatorio de la empresa
        int totalRegistros = listaTransferencias.size();
        double multiplicador = Math.round(ThreadLocalRandom.current().nextDouble(
                Constantes.MIN_MULTIPLICADOR_SALDO,
                Constantes.MAX_MULTIPLICADOR_SALDO + 0.001) * 100.0) / 100.0;
        double saldoInicial = Math.round(multiplicador * totalRegistros * 100.0) / 100.0;

        LOGGER.info("Saldo inicial calculado: " + saldoInicial + " para " + totalRegistros + " transferencias.");

        GestorCompartido gestor = null;
        try {
            gestor = new GestorCompartido(
                    listaTransferencias,
                    saldoInicial,
                    directorio,
                    config.getNombreFicheroInternas(),
                    config.getNombreFicheroExternas(),
                    config.getNombreFicheroSinSaldo(),
                    delimitador
            );

            // Creamos el pool fijo de hilos con ExecutorService
            ExecutorService poolHilos = Executors.newFixedThreadPool(numHilos);
            List<EstadisticasHilo> listaEstadisticas = new ArrayList<>();

            for (int i = 1; i <= numHilos; i++) {
                EstadisticasHilo stats = new EstadisticasHilo(i);
                listaEstadisticas.add(stats);
                Runnable tarea = new TareaProcesadorTransferencias(gestor, stats);
                poolHilos.execute(tarea);
            }

            poolHilos.shutdown();
            poolHilos.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);

            gestor.cerrarFicheros();

            System.out.println("Procesado el fichero de transferencias\n");
            System.out.println(gestor.generarResumenGeneral());

            for (EstadisticasHilo stats : listaEstadisticas) {
                System.out.println(stats.generarResumenTexto());
            }

            LOGGER.info("Procesamiento completado con éxito.");
            System.exit(Constantes.EXIT_OK);

        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error creando los ficheros de salida en SubApProcFT.", e);
            System.out.println("Error al crear los ficheros de resultados en la ubicación indicada.");
            if (gestor != null) {
                gestor.cerrarFicheros();
            }
            System.exit(Constantes.PROC_EXIT_ERROR_IO);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.SEVERE, "Espera del pool de hilos interrumpida.", e);
            if (gestor != null) {
                gestor.cerrarFicheros();
            }
            System.exit(Constantes.PROC_EXIT_INTERRUMPIDO);
        }
    }

    /**
     * Lee el fichero CSV en UTF-8 y valida que no esté vacío, que cada línea tenga 2 campos,
     * que la cuenta tenga 9 dígitos empezando por 1 o 2, y que el importe sea positivo.
     *
     * @param fichero     Fichero CSV de transferencias a leer.
     * @param delimitador Carácter separador configurado.
     * @return Lista de objetos Transferencia validados en memoria.
     * @throws IOException              Si ocurre un error de lectura en disco.
     * @throws IllegalArgumentException Si el fichero está vacío o presenta formato incorrecto.
     */
    private static List<Transferencia> leerYValidarFichero(File fichero, String delimitador)
            throws IOException, IllegalArgumentException {
        List<Transferencia> transferencias = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(fichero), StandardCharsets.UTF_8))) {
            String linea;
            int numLinea = 0;

            while ((linea = br.readLine()) != null) {
                numLinea++;
                String lineaLimpia = linea.trim();
                if (lineaLimpia.isEmpty()) {
                    continue;
                }

                String[] partes = lineaLimpia.split(java.util.regex.Pattern.quote(delimitador), -1);
                if (partes.length != 2) {
                    throw new IllegalArgumentException("Línea " + numLinea + " no tiene 2 campos: " + linea);
                }

                String cuenta = partes[0].trim();
                String importeStr = partes[1].trim().replace(',', '.');

                if (!cuenta.matches("[12][0-9]{8}")) {
                    throw new IllegalArgumentException("Cuenta inválida en línea " + numLinea + ": " + cuenta);
                }

                double importe;
                try {
                    importe = Double.parseDouble(importeStr);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Importe inválido en línea " + numLinea + ": " + importeStr);
                }

                if (Double.isNaN(importe) || Double.isInfinite(importe) || importe <= 0.0) {
                    throw new IllegalArgumentException("Importe fuera de rango en línea " + numLinea + ": " + importe);
                }

                transferencias.add(new Transferencia(cuenta, Math.round(importe * 100.0) / 100.0));
            }
        }

        if (transferencias.isEmpty()) {
            throw new IllegalArgumentException("El fichero de transferencias está vacío.");
        }

        return transferencias;
    }
}

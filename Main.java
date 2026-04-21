import algorithm.BatAlgorithmDRP;
import io.DatasetReader;
import model.Bat;
import model.Node;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Main {

    public static void main(String[] args) {

        // =========================================================
        // 1. KONFIGURASI UMUM
        // =========================================================
        // Folder utama tempat seluruh hasil pengujian disimpan.
        // Di dalamnya nanti akan dibuat subfolder:
        // - convergence
        // - detail
        // - summary
        String outputFolder = "D:/Bat Algorithm/src/output";

        // Parameter Bat Algorithm
        // alpha   : faktor pengurang loudness
        // gamma   : faktor peningkat pulse rate
        // initialA: loudness awal
        // initialR: pulse rate awal
        double alpha = 0.9;
        double gamma = 0.9;
        double initialA = 0.9;
        double initialR = 0.3;

        // Parameter Drone Routing Problem
        // batteryCapacity         : kapasitas baterai maksimum drone
        // energyPerUnitDistance   : konsumsi energi per satuan jarak
        double batteryCapacity = 4000.0;
        double energyPerUnitDistance = 20.0;

        // Mode fitness:
        // true  -> fitness = 1 / totalDistance  (makin besar makin baik)
        // false -> fitness = totalDistance      (makin kecil makin baik)
        boolean useInverseFitness = true;

        // Batas jumlah percobaan untuk membangkitkan kandidat unik
        // pada proses 2-opt / 3-opt
        int maxCandidateTriesMultiplier = 20;

        // Jumlah bat terbaik yang boleh dijadikan sumber local search
        int topBestCount = 3;

        // Seed dasar untuk random.
        // Setiap skenario nanti akan mendapat seed berbeda
        // berdasarkan baseSeed + nomor skenario.
        long baseSeed = 42L;

        // =========================================================
        // 2. DATASET YANG AKAN DIUJI
        // =========================================================
        // Daftar file dataset yang ingin dijalankan.
        // Jika ingin banyak dataset, tinggal tambahkan path lainnya.
        String[] datasetPaths = {
                "D:/Bat Algorithm/src/dataset/dataset50.csv",
        };

        // =========================================================
        // 3. VARIASI PARAMETER PENGUJIAN
        // =========================================================
        // Variasi population size
        int[] populationVariations = {100};

        // Variasi jumlah iterasi / generation
        int[] maxGenerationVariations = {200, 500, 1000};

        // =========================================================
        // 4. BANGUN SEMUA SKENARIO PENGUJIAN
        // =========================================================
        // Setiap kombinasi:
        // dataset x population size x max generation
        // akan menjadi satu skenario pengujian.
        List<Scenario> scenarios = new ArrayList<>();
        int scenarioCounter = 0;

        for (String datasetPath : datasetPaths) {
            // Ambil nama file dataset, misal: dataset50.csv
            String datasetName = Paths.get(datasetPath).getFileName().toString();

            // Hilangkan extension, misal: dataset50
            String datasetBaseName = removeExtension(datasetName);

            // Kombinasikan dengan setiap nilai population size
            for (int populationSize : populationVariations) {

                // Kombinasikan juga dengan setiap nilai max generation
                for (int maxIteration : maxGenerationVariations) {

                    // Tiap skenario diberi seed berbeda
                    long scenarioSeed = baseSeed + scenarioCounter;

                    // Contoh nama skenario:
                    // dataset50_P100_G200
                    String scenarioName = datasetBaseName + "_P" + populationSize + "_G" + maxIteration;

                    // Simpan skenario ke dalam list
                    scenarios.add(new Scenario(
                            scenarioName,
                            datasetPath,
                            populationSize,
                            maxIteration,
                            scenarioSeed
                    ));

                    scenarioCounter++;
                }
            }
        }

        // =========================================================
        // 5. JALANKAN SEMUA SKENARIO
        // =========================================================
        // Setelah semua skenario dibentuk, jalankan satu per satu.
        runAllExperiments(
                scenarios,
                outputFolder,
                alpha,
                gamma,
                initialA,
                initialR,
                batteryCapacity,
                energyPerUnitDistance,
                useInverseFitness,
                maxCandidateTriesMultiplier,
                topBestCount
        );
    }

    /**
     * Method utama untuk menjalankan seluruh skenario pengujian.
     * Tugas method ini:
     * 1. Membuat folder output
     * 2. Menjalankan tiap skenario
     * 3. Menyimpan log detail
     * 4. Menyimpan file convergence
     * 5. Menyimpan summary per skenario
     * 6. Menyimpan master summary seluruh skenario
     */
    private static void runAllExperiments(List<Scenario> scenarios,
                                          String outputFolder,
                                          double alpha,
                                          double gamma,
                                          double initialA,
                                          double initialR,
                                          double batteryCapacity,
                                          double energyPerUnitDistance,
                                          boolean useInverseFitness,
                                          int maxCandidateTriesMultiplier,
                                          int topBestCount) {

        // Simpan output console asli.
        // Ini penting karena nanti System.out akan diarahkan ke file detail.
        PrintStream originalOut = System.out;

        try {
            // Folder utama output
            Path rootOutputDir = Paths.get(outputFolder);

            // Subfolder untuk menyimpan grafik convergence
            Path convergenceDir = rootOutputDir.resolve("convergence");

            // Subfolder untuk log detail proses algoritma
            Path detailDir = rootOutputDir.resolve("detail");

            // Subfolder untuk ringkasan hasil tiap skenario
            Path summaryDir = rootOutputDir.resolve("summary");

            // Pastikan semua folder tersedia
            Files.createDirectories(convergenceDir);
            Files.createDirectories(detailDir);
            Files.createDirectories(summaryDir);

            // File ringkasan utama seluruh skenario
            Path masterSummaryPath = summaryDir.resolve("master_summary.csv");

            // Buka writer untuk master summary.
            // TRUNCATE_EXISTING berarti file lama akan ditimpa.
            try (BufferedWriter masterSummaryWriter = Files.newBufferedWriter(
                    masterSummaryPath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            )) {
                // Header CSV master summary
                masterSummaryWriter.write("scenario,dataset,population,maxGeneration,totalDistance,totalEnergy,rechargeCount,fitness,computationTimeMs,feasible,status,errorMessage,detailFile,convergenceFile,summaryFile");
                masterSummaryWriter.newLine();

                // Tampilkan informasi awal ke console asli
                originalOut.println("Total skenario: " + scenarios.size());
                originalOut.println("Root output   : " + rootOutputDir.toAbsolutePath());
                originalOut.println("- convergence : " + convergenceDir.toAbsolutePath());
                originalOut.println("- detail      : " + detailDir.toAbsolutePath());
                originalOut.println("- summary     : " + summaryDir.toAbsolutePath());
                originalOut.println("====================================================");

                // Jalankan tiap skenario satu per satu
                for (int i = 0; i < scenarios.size(); i++) {
                    Scenario scenario = scenarios.get(i);

                    // Ubah nama skenario menjadi aman untuk nama file
                    String safeName = toSafeFileName(scenario.name);

                    // Tentukan path file output per skenario
                    Path detailPath = detailDir.resolve(safeName + "_detail.txt");
                    Path convergencePath = convergenceDir.resolve(safeName + "_convergence.csv");
                    Path summaryPath = summaryDir.resolve(safeName + "_summary.txt");

                    originalOut.println("Menjalankan skenario " + (i + 1) + "/" + scenarios.size() + ": " + scenario.name);

                    // Catat waktu mulai
                    long startTime = System.nanoTime();

                    // Variabel untuk menampung hasil
                    Bat bestBat = null;
                    BatAlgorithmDRP algorithm = null;
                    boolean success = false;
                    String errorMessage = "";

                    try (PrintStream fileOut = new PrintStream(
                            Files.newOutputStream(
                                    detailPath,
                                    StandardOpenOption.CREATE,
                                    StandardOpenOption.TRUNCATE_EXISTING
                            ),
                            true,
                            StandardCharsets.UTF_8
                    )) {

                        // Arahkan seluruh System.out ke file detail
                        System.setOut(fileOut);

                        // Tulis informasi skenario ke file detail
                        System.out.println("====================================================");
                        System.out.println("SKENARIO        : " + scenario.name);
                        System.out.println("Dataset         : " + scenario.datasetPath);
                        System.out.println("Population Size : " + scenario.populationSize);
                        System.out.println("Max Generation  : " + scenario.maxIteration);
                        System.out.println("Seed            : " + scenario.seed);
                        System.out.println("====================================================");

                        // Baca node dari dataset
                        List<Node> nodes = DatasetReader.readNodes(scenario.datasetPath);

                        // Bangun matriks jarak dari daftar node
                        double[][] distanceMatrix = DatasetReader.buildDistanceMatrix(nodes);

                        // Bentuk objek algoritma BA untuk DRP
                        algorithm = new BatAlgorithmDRP(
                                nodes,
                                distanceMatrix,
                                scenario.populationSize,
                                scenario.maxIteration,
                                alpha,
                                gamma,
                                initialA,
                                initialR,
                                scenario.seed,
                                batteryCapacity,
                                energyPerUnitDistance,
                                useInverseFitness,
                                maxCandidateTriesMultiplier,
                                topBestCount
                        );

                        // Jalankan algoritma
                        algorithm.run();

                        // Ambil solusi terbaik global
                        bestBat = algorithm.getGlobalBest();

                        // Validasi hasil
                        if (bestBat == null) {
                            throw new IllegalStateException("Global best bernilai null setelah run().");
                        }

                        // Jika sampai sini tidak ada error, berarti sukses
                        success = true;

                    } catch (Exception e) {
                        // Simpan pesan error jika terjadi masalah
                        errorMessage = e.toString();

                    } finally {
                        // Sangat penting:
                        // kembalikan output ke console asli
                        System.setOut(originalOut);
                    }

                    // Catat waktu selesai
                    long endTime = System.nanoTime();
                    long runtimeMs = (endTime - startTime) / 1_000_000;

                    // =========================================
                    // JIKA SKENARIO BERHASIL
                    // =========================================
                    if (success) {

                        // Simpan file convergence
                        writeConvergenceFile(convergencePath, algorithm.getConvergenceHistory());

                        // Simpan file summary per skenario
                        writeScenarioSummaryFile(summaryPath, scenario, bestBat, runtimeMs, detailPath, convergencePath);

                        // Tulis baris hasil ke master summary
                        masterSummaryWriter.write(
                                quoteCsv(scenario.name) + "," +
                                        quoteCsv(scenario.datasetPath) + "," +
                                        scenario.populationSize + "," +
                                        scenario.maxIteration + "," +
                                        formatNumber(bestBat.getTotalDistance()) + "," +
                                        formatNumber(bestBat.getTotalEnergy()) + "," +
                                        bestBat.getRechargeCount() + "," +
                                        formatNumber(bestBat.getFitness()) + "," +
                                        runtimeMs + "," +
                                        bestBat.isFeasible() + "," +
                                        quoteCsv("SUCCESS") + "," +
                                        quoteCsv("") + "," +
                                        quoteCsv(detailPath.toString()) + "," +
                                        quoteCsv(convergencePath.toString()) + "," +
                                        quoteCsv(summaryPath.toString())
                        );
                        masterSummaryWriter.newLine();
                        masterSummaryWriter.flush();

                        // Info ke console
                        originalOut.println("  berhasil -> " + scenario.name);
                        originalOut.println("  detail   -> " + detailPath);
                        originalOut.println("  conv     -> " + convergencePath);
                        originalOut.println("  summary  -> " + summaryPath);

                    } else {
                        // =========================================
                        // JIKA SKENARIO GAGAL
                        // =========================================

                        // Buat file convergence versi gagal
                        writeFailedConvergenceFile(convergencePath, errorMessage);

                        // Buat file summary versi gagal
                        writeFailedScenarioSummaryFile(summaryPath, scenario, runtimeMs, errorMessage, detailPath, convergencePath);

                        // Tulis error ke master summary
                        masterSummaryWriter.write(
                                quoteCsv(scenario.name) + "," +
                                        quoteCsv(scenario.datasetPath) + "," +
                                        scenario.populationSize + "," +
                                        scenario.maxIteration + "," +
                                        quoteCsv("ERROR") + "," +
                                        quoteCsv("ERROR") + "," +
                                        quoteCsv("ERROR") + "," +
                                        quoteCsv("ERROR") + "," +
                                        runtimeMs + "," +
                                        quoteCsv("ERROR") + "," +
                                        quoteCsv("FAILED") + "," +
                                        quoteCsv(errorMessage) + "," +
                                        quoteCsv(detailPath.toString()) + "," +
                                        quoteCsv(convergencePath.toString()) + "," +
                                        quoteCsv(summaryPath.toString())
                        );
                        masterSummaryWriter.newLine();
                        masterSummaryWriter.flush();

                        // Info ke console
                        originalOut.println("  gagal    -> " + scenario.name);
                        originalOut.println("  pesan    -> " + errorMessage);
                    }
                }
            }

            // Semua skenario selesai
            originalOut.println("====================================================");
            originalOut.println("Semua pengujian selesai.");
            originalOut.println("Master summary: " + masterSummaryPath);
            originalOut.println("====================================================");

        } catch (IOException e) {
            // Error umum saat membuat folder atau file output
            originalOut.println("Gagal membuat output pengujian: " + e.getMessage());
        }
    }

    /**
     * Menulis file convergence untuk skenario yang berhasil.
     * Isi file:
     * generation,avg_fitness,best_fitness
     */
    private static void writeConvergenceFile(Path convergencePath,
                                             List<BatAlgorithmDRP.ConvergenceRecord> records) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(
                convergencePath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            // Header CSV
            writer.write("generation,avg_fitness,best_fitness");
            writer.newLine();

            // Tulis tiap record convergence
            for (BatAlgorithmDRP.ConvergenceRecord record : records) {
                writer.write(record.toCsvRow());
                writer.newLine();
            }
        }
    }

    /**
     * Menulis file convergence untuk skenario yang gagal.
     * Tujuannya agar struktur file tetap ada walaupun eksperimen error.
     */
    private static void writeFailedConvergenceFile(Path convergencePath, String errorMessage) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(
                convergencePath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            writer.write("generation,avg_fitness,best_fitness");
            writer.newLine();
            writer.write("ERROR,ERROR,ERROR");
            writer.newLine();
            writer.write("# " + errorMessage);
            writer.newLine();
        }
    }

    /**
     * Menulis file summary per skenario yang berhasil.
     * Ringkasan ini berisi metrik utama hasil akhir.
     */
    private static void writeScenarioSummaryFile(Path summaryPath,
                                                 Scenario scenario,
                                                 Bat bestBat,
                                                 long runtimeMs,
                                                 Path detailPath,
                                                 Path convergencePath) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(
                summaryPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            writer.write("Scenario = " + scenario.name); writer.newLine();
            writer.write("Dataset = " + scenario.datasetPath); writer.newLine();
            writer.write("P = " + scenario.populationSize); writer.newLine();
            writer.write("G = " + scenario.maxIteration); writer.newLine();

            // TJ = Total Jarak
            writer.write("TJ = " + formatNumber(bestBat.getTotalDistance())); writer.newLine();

            // TE = Total Energi
            writer.write("TE = " + formatNumber(bestBat.getTotalEnergy())); writer.newLine();

            // JPU = Jumlah Pengisian Ulang
            writer.write("JPU = " + bestBat.getRechargeCount()); writer.newLine();

            // F = Fitness
            writer.write("F = " + formatNumber(bestBat.getFitness())); writer.newLine();

            // WK = Waktu Komputasi
            writer.write("WK = " + runtimeMs + " ms"); writer.newLine();

            // Status feasible
            writer.write("Feasible = " + bestBat.isFeasible()); writer.newLine();

            // Lokasi file output terkait
            writer.write("Detail File = " + detailPath); writer.newLine();
            writer.write("Convergence File = " + convergencePath); writer.newLine();

            // Rute terbaik
            writer.write("Best Customer Route = " + bestBat.getCustomerRoute()); writer.newLine();
            writer.write("Best Full Route = " + bestBat.getFullRoute()); writer.newLine();
        }
    }

    /**
     * Menulis file summary untuk skenario yang gagal.
     */
    private static void writeFailedScenarioSummaryFile(Path summaryPath,
                                                       Scenario scenario,
                                                       long runtimeMs,
                                                       String errorMessage,
                                                       Path detailPath,
                                                       Path convergencePath) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(
                summaryPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            writer.write("Scenario = " + scenario.name); writer.newLine();
            writer.write("Dataset = " + scenario.datasetPath); writer.newLine();
            writer.write("P = " + scenario.populationSize); writer.newLine();
            writer.write("G = " + scenario.maxIteration); writer.newLine();
            writer.write("TJ = ERROR"); writer.newLine();
            writer.write("TE = ERROR"); writer.newLine();
            writer.write("JPU = ERROR"); writer.newLine();
            writer.write("F = ERROR"); writer.newLine();
            writer.write("WK = " + runtimeMs + " ms"); writer.newLine();
            writer.write("Status = FAILED"); writer.newLine();
            writer.write("Error = " + errorMessage); writer.newLine();
            writer.write("Detail File = " + detailPath); writer.newLine();
            writer.write("Convergence File = " + convergencePath); writer.newLine();
        }
    }

    /**
     * Menghapus extension file.
     * Contoh:
     * dataset50.csv -> dataset50
     */
    private static String removeExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex == -1) {
            return fileName;
        }

        return fileName.substring(0, dotIndex);
    }

    /**
     * Mengubah teks menjadi aman dipakai sebagai nama file.
     * Karakter selain huruf, angka, titik, underscore, dan dash
     * akan diganti menjadi underscore.
     */
    private static String toSafeFileName(String text) {
        return text.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    /**
     * Memberi tanda kutip pada teks CSV dan meng-escape
     * tanda kutip ganda di dalam string.
     */
    private static String quoteCsv(String text) {
        if (text == null) {
            return "\"\"";
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    /**
     * Memformat angka menjadi 10 digit desimal
     * dengan Locale.US agar separator desimal selalu titik.
     */
    private static String formatNumber(double value) {
        return String.format(Locale.US, "%.10f", value);
    }

    /**
     * Class kecil untuk menyimpan satu skenario pengujian.
     * Satu objek Scenario berisi:
     * - nama skenario
     * - path dataset
     * - population size
     * - max iteration
     * - seed
     */
    private static class Scenario {
        private final String name;
        private final String datasetPath;
        private final int populationSize;
        private final int maxIteration;
        private final long seed;

        public Scenario(String name,
                        String datasetPath,
                        int populationSize,
                        int maxIteration,
                        long seed) {
            this.name = name;
            this.datasetPath = datasetPath;
            this.populationSize = populationSize;
            this.maxIteration = maxIteration;
            this.seed = seed;
        }
    }
}
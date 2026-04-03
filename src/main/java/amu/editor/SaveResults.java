package amu.editor;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class SaveResults {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Usage: SaveResults <nbServeurs> <opsParClient>");
            return;
        }

        int serverCount = Integer.parseInt(args[0]);
        int opsPerClient = Integer.parseInt(args[1]);

        int[] clients = {1, 5, 10, 20};

        String csvName = "results_" + serverCount + "_servers.csv";

        try (PrintWriter csv = new PrintWriter(new FileWriter(csvName))) {

            // header (important for Excel)
            csv.println("servers,clients,ops_per_client,latency_ms,throughput_ops_s,total_time_s");

            for (int c : clients) {
                System.out.println("\nTest avec " + c + " clients...");

                LoadTest.LoadTestResult r =
                        LoadTest.runBenchmark(c, opsPerClient, "127.0.0.1", 9000);

                LoadTest.printResult(r);

                // save everything cleanly
                csv.printf("%d,%d,%d,%.3f,%.3f,%.3f%n",
                        serverCount,
                        c,
                        opsPerClient,
                        r.avgLatencyMs,
                        r.throughput,
                        r.totalSeconds);

                Thread.sleep(1000);
            }
        }

        System.out.println("\n✔ CSV généré : " + csvName);
    }
}
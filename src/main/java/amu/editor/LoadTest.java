package amu.editor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LoadTest {

    public static class LoadTestResult {
        public final int clientCount;
        public final int opsPerClient;
        public final int totalOpsRequested;
        public final int totalOpsConfirmed;
        public final double totalSeconds;
        public final double avgLatencyMs;
        public final double minLatencyMs;
        public final double maxLatencyMs;
        public final double throughput;

        public LoadTestResult(int clientCount, int opsPerClient,
                              int totalOpsRequested, int totalOpsConfirmed,
                              double totalSeconds, double avgLatencyMs,
                              double minLatencyMs, double maxLatencyMs,
                              double throughput) {
            this.clientCount = clientCount;
            this.opsPerClient = opsPerClient;
            this.totalOpsRequested = totalOpsRequested;
            this.totalOpsConfirmed = totalOpsConfirmed;
            this.totalSeconds = totalSeconds;
            this.avgLatencyMs = avgLatencyMs;
            this.minLatencyMs = minLatencyMs;
            this.maxLatencyMs = maxLatencyMs;
            this.throughput = throughput;
        }
    }

    public static LoadTestResult runBenchmark(int clientCount, int opsPerClient,
                                              String dispatchHost, int dispatchPort)
            throws InterruptedException {

        List<Long> latenciesNs = Collections.synchronizedList(new ArrayList<>());
        List<Thread> threads = new ArrayList<>();

        long globalStart = System.nanoTime();

        for (int i = 0; i < clientCount; i++) {
            Thread t = new Thread(
                    new StressClient(dispatchHost, dispatchPort, opsPerClient, i + 1, latenciesNs)
            );
            threads.add(t);
            t.start();
        }

        for (Thread t : threads) {
            t.join();
        }

        long globalEnd = System.nanoTime();

        int totalOpsRequested = clientCount * opsPerClient;
        int totalOpsConfirmed = latenciesNs.size();

        double totalSeconds = (globalEnd - globalStart) / 1_000_000_000.0;
        double throughput = (totalSeconds > 0) ? totalOpsConfirmed / totalSeconds : 0.0;

        double avgLatencyMs = 0.0;
        double minLatencyMs = 0.0;
        double maxLatencyMs = 0.0;

        if (!latenciesNs.isEmpty()) {
            long sum = 0L;
            long min = Long.MAX_VALUE;
            long max = Long.MIN_VALUE;

            for (long latency : latenciesNs) {
                sum += latency;
                if (latency < min) min = latency;
                if (latency > max) max = latency;
            }

            avgLatencyMs = (sum / (double) latenciesNs.size()) / 1_000_000.0;
            minLatencyMs = min / 1_000_000.0;
            maxLatencyMs = max / 1_000_000.0;
        }

        return new LoadTestResult(
                clientCount,
                opsPerClient,
                totalOpsRequested,
                totalOpsConfirmed,
                totalSeconds,
                avgLatencyMs,
                minLatencyMs,
                maxLatencyMs,
                throughput
        );
    }

    public static void printResult(LoadTestResult r) {
        System.out.println("RÉSULTATS DU TEST DE CHARGE");
        System.out.println("Clients               : " + r.clientCount);
        System.out.println("Opérations / client   : " + r.opsPerClient);
        System.out.println("Opérations demandées  : " + r.totalOpsRequested);
        System.out.println("Opérations confirmées : " + r.totalOpsConfirmed);
        System.out.printf("Temps total (s)       : %.3f%n", r.totalSeconds);
        System.out.printf("Latence moyenne (ms)  : %.3f%n", r.avgLatencyMs);
        System.out.printf("Latence min (ms)      : %.3f%n", r.minLatencyMs);
        System.out.printf("Latence max (ms)      : %.3f%n", r.maxLatencyMs);
        System.out.printf("Débit (ops/s)         : %.3f%n", r.throughput);
    }

    public static void main(String[] args) throws InterruptedException {
        if (args.length < 2) {
            System.out.println("Usage : java amu.editor.LoadTest <nbClients> <opsParClient> [dispatchHost] [dispatchPort]");
            return;
        }

        int clientCount = Integer.parseInt(args[0]);
        int opsPerClient = Integer.parseInt(args[1]);

        String dispatchHost = (args.length >= 3) ? args[2] : "127.0.0.1";
        int dispatchPort = (args.length >= 4) ? Integer.parseInt(args[3]) : 9000;

        LoadTestResult result = runBenchmark(clientCount, opsPerClient, dispatchHost, dispatchPort);
        printResult(result);
    }
}
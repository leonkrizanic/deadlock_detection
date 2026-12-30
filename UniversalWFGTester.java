import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CountDownLatch;

public class UniversalWFGTester {

    private static String model = "";
    private static int N = 0;

    // Čuva graf ovisnosti: za svaki proces lista procesa o kojima ovisi
    private static Map<Integer, List<Integer>> wfgGraph = new HashMap<>();

    // Za KSP model: bilježi prag P u "P-out-of-Q" (processId -> P)
    private static Map<Integer, Integer> kspThresholds = new HashMap<>();

    public static void main(String[] args) {
        // Omogućuje odabir datoteke preko argumenta ili podrazumijevano WFG.txt
        String wfgFileName = (args.length > 0) ? args[0] : "WFG.txt";

        System.out.println("==================================================");
        System.out.println(" Učitavanje postavki iz: " + wfgFileName);

        // 1. Parsiranje odabrane WFG konfiguracije
        parseWFGFile(wfgFileName);

        if (N <= 0 || model.isEmpty()) {
            System.err.println("[GREŠKA] Neispravna konfiguracija u datoteci " + wfgFileName + "!");
            return;
        }

        System.out.println(" Algoritam/Model: " + model);
        System.out.println(" Ukupan broj procesa (N): " + N);
        System.out.println("==================================================");

        Process[] processes = new Process[N];
        CountDownLatch initLatch = new CountDownLatch(N);

        // 2. Paralelno pokretanje Linkera i instanciranje procesa u zasebnim dretvama
        for (int i = 0; i < N; i++) {
            final int processId = i;
            new Thread(() -> {
                try {
                    // Linker spajanje u posebnoj dretvi spriječava blokiranje sockets veza
                    Linker comm = new Linker("process", processId, N);

                    // Instanciranje procesne klase ovisno o odabranom modelu
                    processes[processId] = createProcessInstance(model, comm);

                } catch (Exception e) {
                    System.err.println("[GREŠKA] Inicijalizacija procesa P" + processId + " nije uspjela!");
                    e.printStackTrace();
                } finally {
                    initLatch.countDown();
                }
            }, "Init-Thread-P" + processId).start();
        }

        try {
            // Čekanje da se svi Linker procesi međusobno mrežno povežu
            initLatch.await();
            System.out.println("\n[OK] Svi procesi uspješno povezani u mrežu.");

            // Stabilizacija mrežnih kanala
            Thread.sleep(1000);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[GREŠKA] Inicijalizacija mreže prekinuta.");
            return;
        }

        // 3. Pokretanje algoritma za detekciju zastoja slanjem inicijalnih poruka
        System.out.println("\n---------------------------------------------------");
        System.out.println(" Pokretanje detekcije zastoja za model: " + model);
        System.out.println("---------------------------------------------------\n");

        startDeadlockDetection(processes);

        // Zadržavanje main dretve radi obrade svih asinhronih mrežnih poruka
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("\n[ZAVRŠETAK] Testiranje za " + wfgFileName + " kompletirano.");
    }

    /**
     * Stvara odgovarajuću instancu procesne klase na temelju modela.
     */
    private static Process createProcessInstance(String model, Linker comm) {
        switch (model.toUpperCase()) {
            case "MM":
                return new MMProcess(comm);
            case "AND":
                return new CMHAndProcess(comm);
            case "OR":
                return new CMHOrProcess(comm);
            case "KSP":
            case "POUTOFAQ":
                return new KSProcess(comm);
            default:
                throw new IllegalArgumentException("Nepoznat model/algoritam: " + model);
        }
    }

    /**
     * Pokreće detekciju zastoja slanjem inicijalnih poruka/sondi ovisnim susjedima.
     */
    private static void startDeadlockDetection(Process[] processes) {
        if (model.equalsIgnoreCase("KSP") || model.equalsIgnoreCase("POUTOFAQ")) {
            for (int i = 0; i < N; i++) {
                List<Integer> neighbors = wfgGraph.getOrDefault(i, Collections.emptyList());
                if (neighbors.isEmpty()) continue;
                IntLinkedList targets = new IntLinkedList();
                for (int dest : neighbors) targets.add(dest);
                IntLinkedList inNeighbors = new IntLinkedList();
                for (int j = 0; j < N; j++) {
                    if (wfgGraph.getOrDefault(j, Collections.emptyList()).contains(i)) inNeighbors.add(j);
                }
                ((KSProcess) processes[i]).prepareRequest(kspThresholds.getOrDefault(i, 1), targets, inNeighbors);
            }
            try { Thread.sleep(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            for (int i = 0; i < N; i++) {
                if (!wfgGraph.getOrDefault(i, Collections.emptyList()).isEmpty()) {
                    ((KSProcess) processes[i]).snapshot_Initiate();
                    break;
                }
            }
            return;
        }
        if (model.equalsIgnoreCase("OR")) {
            for (int i = 0; i < N; i++) {
                List<Integer> neighbors = wfgGraph.getOrDefault(i, Collections.emptyList());
                if (neighbors.isEmpty()) continue;
                IntLinkedList targets = new IntLinkedList();
                for (int dest : neighbors) targets.add(dest);
                ((CMHOrProcess) processes[i]).prepareDiffusion(targets);
            }
            try { Thread.sleep(300); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        for (int i = 0; i < N; i++) {
            List<Integer> neighbors = wfgGraph.getOrDefault(i, Collections.emptyList());
            if (neighbors.isEmpty()) continue;
            IntLinkedList targets = new IntLinkedList();
            for (int dest : neighbors) targets.add(dest);
            Process p = processes[i];
            switch (model.toUpperCase()) {
                case "MM":
                    ((MMProcess) p).block(neighbors.get(0));
                    break;
                case "AND":
                    ((CMHAndProcess) p).requestResources(targets);
                    break;
                case "OR":
                    ((CMHOrProcess) p).initiateDiffusion(targets);
                    break;
                default:
                    throw new IllegalArgumentException("Nepoznat model/algoritam: " + model);
            }
            try { Thread.sleep(300); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    /**
     * Vraća naziv početnog taga poruke ovisno o primijenjenom modelu.
     */
    private static String getInitialTagForModel(String model) {
        switch (model.toUpperCase()) {
            case "MM":
                return "probe";
            case "AND":
                return "probe";
            case "OR":
                return "query";
            case "KSP":
            case "POUTOFAQ":
                return "FLOOD";
            default:
                return "request";
        }
    }

    /**
     * Učitava konfiguraciju iz zadane WFG tekstualne datoteke.
     */
    private static void parseWFGFile(String filePath) {
        Set<Integer> uniqueNodes = new HashSet<>();
        wfgGraph.clear();
        kspThresholds.clear();
        N = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            boolean isFirstLine = true;

            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                // Prva ne-prazna linija određuje algoritam/model
                if (isFirstLine) {
                    model = line.trim();
                    isFirstLine = false;
                    continue;
                }

                // Format linije: src : dest1, dest2 ; pValue
                String[] parts = line.split(":");
                if (parts.length < 2) continue;

                int src = Integer.parseInt(parts[0].trim());
                uniqueNodes.add(src);

                String rightPart = parts[1].trim();
                int pValue = 1;

                if (rightPart.contains(";")) {
                    String[] subParts = rightPart.split(";");
                    rightPart = subParts[0].trim();
                    pValue = Integer.parseInt(subParts[1].trim());
                }

                kspThresholds.put(src, pValue);

                List<Integer> dests = new ArrayList<>();
                if (!rightPart.isEmpty()) {
                    String[] targets = rightPart.split(",");
                    for (String t : targets) {
                        t = t.trim();
                        if (!t.isEmpty()) {
                            int targetId = Integer.parseInt(t);
                            dests.add(targetId);
                            uniqueNodes.add(targetId);
                        }
                    }
                }

                wfgGraph.put(src, dests);
            }

            // Automatski izračun ukupnog broja procesa N na temelju najvećeg ID-a
            for (Integer node : uniqueNodes) {
                if (node >= N) {
                    N = node + 1;
                }
            }

        } catch (IOException e) {
            System.err.println("[GREŠKA] Ne mogu pročitati datoteku: " + filePath);
            e.printStackTrace();
        }
    }
}
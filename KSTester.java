import java.util.*;

public class KSTester {

    public static void main(String[] args) throws Exception {
        int numProcesses = 3;
        System.out.println("=== Pokretanje KSP Deadlock Detection Testa (N = " + numProcesses + ") ===");

        // 1. Inicijalizacija simulated mrežnih poveznica (Linker simulacija ili stvarni Linkeri)
        Linker[] linkers = createSimulatedTopology(numProcesses);

        // 2. Stvaranje KSP procesa
        KSProcess[] processes = new KSProcess[numProcesses];
        for (int i = 0; i < numProcesses; i++) {
            processes[i] = new KSProcess(linkers[i]);
        }

        // Kratka pauza za pokretanje ListenerThread dretvi
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        // 3. Postavljanje topologije ovisnosti (graf čekanja za P-out-of-Q)
        // Primjer deadloc-a u krugu:
        // P0 čeka 1 od {P1, P2}
        // P1 čeka 1 od {P2}
        // P2 čeka 1 od {P0}

        IntLinkedList targetsP0 = new IntLinkedList();
        targetsP0.add(1);
        targetsP0.add(2);

        IntLinkedList targetsP1 = new IntLinkedList();
        targetsP1.add(2);

        IntLinkedList targetsP2 = new IntLinkedList();
        targetsP2.add(0);

        // 4. Simulacija ulaska procesa u stanje blokade (REQUEST)
        System.out.println("\n--- Postavljanje procesa u blokadu ---");

        // P1 i P2 ulaze u blokadu i čekaju odaziv
        processes[1].requestSend(1, targetsP1); // P1 čeka P2
        processes[2].requestSend(1, targetsP2); // P2 čeka P0

        // P0 inicira detekciju zastoja
        System.out.println("\n--- P0 inicira snapshot/flood detekciju ---");
        processes[0].requestSend(1, targetsP0); // P0 čeka P1 ili P2

        // 5. Čekanje da se poruke (FLOOD, ECHO, SHORT) proslave kroz mrežu
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("\n=== Test završen. Provjerite konzolu za 'DEADLOCK DETEKTIRAN' poruku. ===");
        System.exit(0);
    }

    /**
     * Pomoćna metoda za stvaranje mrežnih veza između procesa.
     * Prilagodite ovo ovisno o tome koristi li vaš okvir In-Memory Linker ili Socket Linker.
     */
    private static Linker[] createSimulatedTopology(int N) throws Exception {
        Linker[] linkers = new Linker[N];
        String basename = "process"; // Potreban naziv za Connector

        for (int i = 0; i < N; i++) {
            linkers[i] = new Linker(basename, i, N);
        }
        return linkers;
    }
}
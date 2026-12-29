import java.io.*;
import java.util.*;

/**
 * Implementacija Chandy-Misra-Haas algoritma za AND model blokade (Sekcija 10.7).
 */
public class CMHAndProcess extends Process {

    // Polje ovisnosti: dependent[j] == true ako P_myId zna da je P_j ovisan o njemu
    private boolean[] dependent;

    // Status procesa
    private boolean isBlocked = false;

    // Skup procesa na koje ovaj proces trenutno ceka (AND model: ceka SVE njih)
    private IntLinkedList waitingOn = new IntLinkedList();

    public CMHAndProcess(Linker initComm) {
        super(initComm);
        this.dependent = new boolean[N];
        for (int i = 0; i < N; i++) {
            this.dependent[i] = false;
        }

        // Pokretanje zasebne dretve slusaca za svaki komunikacijski kanal
        for (int i = 0; i < N; i++) {
            if (i != myId) {
                new ListenerThread(i, this).start();
            }
        }
    }

    /**
     * Simulacija slanja zahtjeva za resursima (AND model - traze se svi iz targetProcs).
     * Akcija blokira proces i pokrece slanje probe poruka.
     */
    public synchronized void requestResources(IntLinkedList targetProcs) {
        this.isBlocked = true;
        this.waitingOn = targetProcs;

        Util.println("[P" + myId + "] BLOKIRAN. Ceka na procese (AND model): " + waitingOn.toString());

        // Provjera lokalne ovisnosti o samom sebi
        if (waitingOn.contains(myId)) {
            System.err.println("==================================================");
            System.err.println("!!! DEADLOCK DETEKTIRAN (Lokalno) na procesu P" + myId + " !!!");
            System.err.println("==================================================");
            return;
        }

        // Algoritam 10.1: Slanje probe(i, j, k) za sve P_j i P_k gdje P_myId ceka P_k
        // U nasem modelu pretpostavljamo da su procesi na razlicitim stranicama/čvorovima
        for (int i = 0; i < waitingOn.size(); i++) {
            int k = waitingOn.getEntry(i);
            sendProbe(myId, myId, k);
        }
    }

    /**
     * Pomocna metoda za slanje probe poruke.
     * @param initiator i - Inicijator detekcije
     * @param sender j - Siljatelj poruke
     * @param receiver k - Primatelj poruke
     */
    private void sendProbe(int initiator, int sender, int receiver) {
        String probePayload = initiator + " " + sender + " " + receiver;
        Util.println("[P" + myId + "] Salje PROBE (" + initiator + ", " + sender + ", " + receiver + ") prema P" + receiver);
        sendMsg(receiver, "probe", probePayload);
    }

    /**
     * Obrada pristiglih poruka s mreze.
     */
    @Override
    public synchronized void handleMsg(Msg m, int src, String tag) {
        if (tag.equals("probe")) {
            // Parsiranje trojke (i, j, k)
            StringTokenizer st = new StringTokenizer(m.getMessage().trim());
            int i = Integer.parseInt(st.nextToken()); // Inicijator
            int j = Integer.parseInt(st.nextToken()); // Posiljatelj
            int k = Integer.parseInt(st.nextToken()); // Primatelj (trebao bi biti myId)

            Util.println("[P" + myId + "] Primio PROBE (" + i + ", " + j + ", " + k + ") od P" + src);

            // Provjera uvjeta iz Algoritma 10.1:
            // (d) P_k (ovo je P_myId) je blokiran
            // (e) dependent_k[i] je false
            // (f) P_k nije odgovorio na sve zahtjeve
            if (isBlocked && !dependent[i]) {

                // Oznaci da je P_i ovisan o P_k (P_myId)
                dependent[i] = true;

                // Ako se probe vrati svom inicijatoru -> DETEKTIRAN DEADLOCK!
                if (k == i) {
                    System.err.println("==================================================");
                    System.err.println("!!! DEADLOCK DETEKTIRAN od strane procesa P" + myId + " !!!");
                    System.err.println("Ciklus blokade u AND modelu ukljucuje inicijatora P" + i);
                    System.err.println("==================================================");
                } else {
                    // Inače, proslijedi probe dalje svim procesima o kojima P_k ovisi
                    for (int idx = 0; idx < waitingOn.size(); idx++) {
                        int n = waitingOn.getEntry(idx);
                        sendProbe(i, myId, n);
                    }
                }
            } else {
                Util.println("[P" + myId + "] Odbačen PROBE (" + i + ", " + j + ", " + k + ") - Uvjeti nisu ispunjeni (Blocked: " + isBlocked + ", Dependent: " + dependent[i] + ")");
            }
        }
    }
}
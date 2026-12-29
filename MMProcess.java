import java.io.*;
import java.util.*;

public class MMProcess extends Process {

    // Oznake procesa: publicLabel (u) i privateLabel (v)
    private long publicLabel;
    private long privateLabel;

    // Model s jednim resursom: id procesa koji drži resurs kojeg mi čekamo (-1 ako smo aktivni)
    private int waitingFor = -1;
    private boolean isBlocked = false;

    // Statik generator za osiguravanje stroge jedinstvenosti novih oznaka (inc_uv)
    private static long globalSequence = 0;

    public MMProcess(Linker initComm) {
        super(initComm);
        // Na početku je u = v = myId (ili bilo koji inicijalni unikatni ID)
        this.publicLabel = myId;
        this.privateLabel = myId;
        this.isBlocked = false;

        // Pokretanje pozadinskih dretvi za osluškivanje mrežnih kanala
        for (int i = 0; i < N; i++) {
            if (isNeighbor(i)) {
                new ListenerThread(i, this).start();
            }
        }
    }

    /**
     * Generira strogo veću i jedinstvenu oznaku: z = inc_uv > max(u, v)
     */
    private synchronized long generateUniqueInc(long u, long v) {
        long maxVal = Math.max(u, v);
        globalSequence++;
        return maxVal + (globalSequence * N) + myId + 1;
    }

    // ------------------------------------------------------------------------
    // Prijelazi stanja (State Transitions)
    // ------------------------------------------------------------------------

    /**
     * 1. BLOCK: Proces se blokira čekajući proces 'targetId'
     */
    public synchronized void block(int targetId) {
        if (this.isBlocked) return;

        // z = inc_uv
        long z = generateUniqueInc(this.publicLabel, this.privateLabel);
        this.publicLabel = z;
        this.privateLabel = z;
        this.isBlocked = true;
        this.waitingFor = targetId;

        Util.println(String.format("[Process %d] BLOCK -> Čeka %d. Nove oznake: u=%d, v=%d",
                myId, targetId, publicLabel, privateLabel));

        // Odmah pokušavamo poslati svoju javnu oznaku u suprotnom smjeru od WFG brida
        sendProbe();
    }

    /**
     * 2. ACTIVATE: Proces dobiva resurs i odblokira se
     */
    public synchronized void activate() {
        if (!this.isBlocked) return;

        this.isBlocked = false;
        this.waitingFor = -1;
        Util.println(String.format("[Process %d] ACTIVATE -> Odblokiran.", myId));
    }

    /**
     * Slanje PROBE poruke procesa koji nas drži u blokadi
     */
    private void sendProbe() {
        if (isBlocked && waitingFor != -1) {
            // Šalje se u suprotnom smjeru brida ovisnosti (čvoru koji drži resurs)
            sendMsg(waitingFor, "PROBE", String.format("%d", this.publicLabel));
        }
    }

    /**
     * Obrada pristiglih mrežnih poruka
     */
    @Override
    public synchronized void handleMsg(Msg m, int src, String tag) {
        if (m == null || m.getMessage() == null || tag == null) return;

        String msgText = m.getMessage().trim();
        if (msgText.isEmpty()) return;

        if (tag.equals("PROBE")) {
            long receivedProbe = Long.parseLong(msgText);
            handleProbe(src, receivedProbe);
        }
    }

    /**
     * 3. TRANSMIT & 4. DETECT
     */
    private synchronized void handleProbe(int sender, long probe) {
        // Ako je primljena oznaka veća od naše javne oznake
        if (probe > this.publicLabel) {

            // 3. TRANSMIT: Propagiraj veću javnu oznaku
            this.publicLabel = probe;
            Util.println(String.format("  -> [Process %d] TRANSMIT od %d: Primljen u=%d. Nova javna oznaka u=%d (v=%d)",
                    myId, sender, probe, this.publicLabel, this.privateLabel));

            // Ako smo i mi u blokadi, nastavi propagaciju u suprotnom smjeru WFG-a
            if (this.isBlocked) {
                sendProbe();
            }

        } else if (probe == this.privateLabel && this.isBlocked) {

            // 4. DETECT: Vlastita privatna oznaka se vratila kružno do nas
            Util.println(String.format("\n>>> ISHOD: DETEKTIRANA JE BLOKADA! Proces %d u cikličkoj blokadi (u=%d, v=%d) <<<",
                    myId, this.publicLabel, this.privateLabel));
            System.out.flush();

            // Sponatno otkazivanje (spontaneous abort) radi razrješavanja blokade
            this.activate();
        } else {
            // Ako je probe < publicLabel, poruka se ignorira po specifikaciji
            Util.println(String.format("  -> [Process %d] Zanemaren PROBE (%d <= u=%d)", myId, probe, publicLabel));
        }
    }
}
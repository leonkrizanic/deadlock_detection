import java.util.*;

public class MMTester {
    public static void main(String[] args) {
        if (args.length < 3) {
            System.out.println("Uporaba: java MMTester <baseName> <myId> <numProc>");
            return;
        }

        try {
            String baseName = args[0];
            int myId = Integer.parseInt(args[1]);
            int numProc = Integer.parseInt(args[2]);

            Linker comm = new Linker(baseName, myId, numProc);
            MMProcess proc = new MMProcess(comm);

            // Kratka stanka za uspostavu mrežnih veza
            Thread.sleep(2000);

            // Simulacija zastoja na 3 procesa (A=0, B=1, C=2)
            // Stvaramo ciklus ovisnosti: 0 čeka 1, 1 čeka 2, 2 čeka 0
            if (myId == 0) {
                Thread.sleep(500);
                proc.block(1); // 0 čeka 1
            } else if (myId == 1) {
                Thread.sleep(1000);
                proc.block(2); // 1 čeka 2
            } else if (myId == 2) {
                Thread.sleep(1500);
                proc.block(0); // 2 čeka 0 -> Nastaje ciklus!
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
public class CMHAndTester {
    public static void main(String[] args) {
        if (args.length < 3) {
            System.out.println("Uporaba: java CMHAndMain <baseName> <myId> <numProc>");
            return;
        }

        try {
            String baseName = args[0];
            int myId = Integer.parseInt(args[1]);
            int numProc = Integer.parseInt(args[2]);

            // Inicijalizacija konektora preko Gargovog Linkera
            Linker comm = new Linker(baseName, myId, numProc);
            CMHAndProcess process = new CMHAndProcess(comm);

            // Sacekaj da se svi procesi medusobno povezu preko NameServera
            Util.mySleep(3000);

            // Stvaranje ciklusa blokade: P_i ceka proces (i + 1) % N
            IntLinkedList waitSet = new IntLinkedList();
            int nextProc = (myId + 1) % numProc;
            waitSet.add(nextProc);

            // P0 dodatno moze cekati i jos neki proces radi demonstracije AND modela
            // (npr. u AND modelu proces ceka SVE navedene resurse)

            process.requestResources(waitSet);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
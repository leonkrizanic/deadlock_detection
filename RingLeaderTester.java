public class RingLeaderTester {
    public static void main(String[] args) throws Exception {
        int myId = Integer.parseInt(args[1]);
        int numProc = Integer.parseInt(args[2]);
        Linker comm = new Linker(args[0], myId, numProc);
        RingLeader r = new RingLeader(comm, Integer.parseInt(args[3]));
        for (int i = 0; i < numProc; i++)
            if (i != myId)
                (new ListenerThread(i, r)).start();
        r.startElection();
        int leader = r.getLeader();
        System.out.println("The leader is: " + leader);
    }
}

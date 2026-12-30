import java.util.StringTokenizer;

public class CMHOrProcess extends Process{
    boolean isBlocked = false;

    IntLinkedList dependentSet = new IntLinkedList();

    int[] num;

    boolean [] wait;

    int[] engagingSender;


    public CMHOrProcess(Linker initComm) {
        super(initComm);
        this.num = new int[N];
        this.wait = new boolean[N];
        this.engagingSender = new int[N];

        for (int i = 0; i < N; i++) {
            this.num[i]=0;
            this.wait[i] = false;
            this.engagingSender[i] = -1;
        }
        for (int i = 0; i < N; i++) {
            if (i != myId) {
                new ListenerThread(i, this).start();
            }
        }
    }

    public synchronized void prepareDiffusion(IntLinkedList ds){
        if(ds == null || ds.size()==0) return;
        this.isBlocked = true;
        this.dependentSet = ds;
    }

    public synchronized void initiateDiffusion(IntLinkedList ds){
        if(ds == null || ds.size()==0) return;

        this.isBlocked = true;
        this.dependentSet = ds;

        this.num[myId] = dependentSet.size();
        this.wait[myId] = true;
        this.engagingSender[myId] = myId;

        Util.println("[P" + myId + "] BLOKIRAN (OR model). Pokreće difuzijsko računanje za skup: " + dependentSet.toString());

        for(int idx = 0;idx < dependentSet.size();idx++){
            int j =dependentSet.getEntry(idx);
            sendQuery(myId,myId,j);
        }

    }

    private void sendQuery(int initiator,int sender,int receiver){
        String payload = initiator+" "+sender+" "+receiver;
        Util.println("[P" + myId + "] Šalje QUERY (" + initiator + ", " + sender + ", " + receiver + ") prema P" + receiver);
        sendMsg(receiver,"query",payload);
    }

    private void sendReply(int initiator, int sender, int receiver) {
        if (receiver == myId) {
            if (initiator == myId) {
                System.err.println("==================================================");
                System.err.println("!!! DEADLOCK DETEKTIRAN (OR Model) od strane procesa P" + myId + " !!!");
                System.err.println("==================================================");
            }
            return;
        }
        String payload = initiator + " " + sender + " " + receiver;
        Util.println("[P" + myId + "] Šalje REPLY (" + initiator + ", " + sender + ", " + receiver + ") prema P" + receiver);
        sendMsg(receiver, "reply", payload);
    }

    @Override
    public synchronized void handleMsg(Msg m,int src,String tag){
        if(m==null || m.getMessage()==null || tag == null) return;

        StringTokenizer st = new StringTokenizer(m.getMessage().trim());

        if(!st.hasMoreTokens()) return;

        int i = Integer.parseInt(st.nextToken());
        int j = Integer.parseInt(st.nextToken());
        int k = Integer.parseInt(st.nextToken());

        if(tag.equals("query")){
            Util.println("[P" + myId + "] Primio QUERY (" + i + ", " + j + ", " + k + ") od P" + j);

            if (!isBlocked) {
                Util.println("[P" + myId + "] Zanemaren QUERY - proces nije blokiran.");
                return;
            }

            if(!wait[i]){
                wait[i] = true;
                engagingSender[i] = j;
                num[i] = dependentSet.size();

                Util.println("[P" + myId + "] Prihvaćen ENGAGING QUERY za inicijatora P" + i + " od P" + j);

                if(num[i]==0){
                    sendReply(i,myId,j);

                }else{
                    for(int idx = 0;idx < dependentSet.size();idx++){
                        int s = dependentSet.getEntry(idx);
                        sendQuery(i,myId,s);

                    }
                }

            }else{
                Util.println("[P" + myId + "] Primljen dodatni QUERY za već angažiranog inicijatora P" + i + " -> Odmah vraća REPLY.");
                sendReply(i,myId,j);
            }
        }else if(tag.equals("reply")){
            Util.println("[P" + myId + "] Primio REPLY (" + i + ", " + j + ", " + k + ") od P" + j);

            if(wait[i]) {
                num[i]--;
                Util.println("[P" + myId + "] Dekrementiran num[" + i + "]. Novo num[" + i + "] = " + num[i]);

                if (num[i] == 0) {
                    //ako smo mi inicijator i svi odgovori su se vratili -> DETEKTIRAN JE DEADLOCK
                    if (i == myId) {
                        System.err.println("==================================================");
                        System.err.println("!!! DEADLOCK DETEKTIRAN (OR Model) od strane procesa P" + myId + " !!!");
                        System.err.println("Sve granane staze difuzijskog računanja vratile su REPLY bez odblokiravanja.");
                        System.err.println("==================================================");
                    } else {
                        int parent = engagingSender[i];
                        Util.println("[P" + myId + "] Svi odgovori za inicijatora P" + i + " primljeni. Vraća REPLY roditelju P" + parent);
                        sendReply(i, myId, parent);
                    }
                }
            }else{
                Util.println("[P" + myId + "] Odbačen REPLY - wait[" + i + "] je false.");
            }

        }

    }
}

import java.io.*;
import java.util.*;

public class KSProcess extends Process{
    boolean wait = false;
    int t = 0; /*sadrži trenutno vrijeme*/
    int t_block =0;
    IntLinkedList in = new IntLinkedList();
    IntLinkedList out = new IntLinkedList();

    int p = 0 ; /* broj odgovora potrebnih za odblokiranje*/
    double w = 1.0;/* drži težinu*/

    private class LocalSnapshot{
        IntLinkedList out = new IntLinkedList();
        IntLinkedList in = new IntLinkedList();
        int t = -1;
        boolean s = false;
        int p = 0 ;



    }
    LocalSnapshot[] LS =new LocalSnapshot[N];

    public  KSProcess(Linker initComm){
        super(initComm);
        this.LS = new LocalSnapshot[N];
        for(int i = 0;i<N;i++){
            this.LS[i] = new LocalSnapshot();
        }
        for(int i = 0;i<N;i++){
            if(i!=myId){
                new ListenerThread(i,this).start();
            }
        }
    }

    /* Događaji izračuna : REQUEST, REPLY,CANCEL */

    public synchronized void requestSend(int requiredP,IntLinkedList targetProcs){
        this.out = targetProcs;
        this.p  = Math.min(requiredP,out.size());
        this.t++;
        this.t_block = this.t;
        this.wait =true;

        Util.println("[P" + myId + "] REQUEST_SEND: Čeka " + p + "-od-" + out.size() + " procesa: " + out.toString());

        snapshot_Initiate();
    }

    public synchronized void prepareRequest(int requiredP, IntLinkedList targetProcs, IntLinkedList inNeighbors) {
        this.out = targetProcs;
        this.in = inNeighbors;
        this.p = Math.min(requiredP, out.size());
        this.t++;
        this.t_block = this.t;
        this.wait = true;
        Util.println("[P" + myId + "] REQUEST: Ceka " + p + "-od-" + out.size() + " procesa: " + out.toString());
    }

    public synchronized void snapshot_Initiate(){

        int init = myId;
        w = 0.0;

        LS[init].t = t_block;
        LS[init].out = copyList(out);
        LS[init].s = true;
        LS[init].in = new IntLinkedList();
        LS[init].p = p;

        double weightPerMsg = 1.0/out.size();

        for(int idx = 0;idx<out.size();idx++){
            int j= out.getEntry(idx);
            sendFlood(myId,init,t_block,weightPerMsg,j);
        }
    }

    /*=============
    Slanje i obrada kontrolnih poruka
    ===============
     */

    private void sendFlood(int sender, int init, int t_init, double weight, int receiver) {
        String payload = init + " " + t_init + " " + weight;
        Util.println("[P" + myId + "] Šalje FLOOD (" + init + ", t=" + t_init + ", w=" + weight + ") prema P" + receiver);
        sendMsg(receiver, "FLOOD", payload);
    }
    private void sendEcho(int sender, int init, int t_init, double weight, int receiver) {
        String payload = init + " " + t_init + " " + weight;
        Util.println("[P" + myId + "] Šalje ECHO (" + init + ", t=" + t_init + ", w=" + weight + ") prema P" + receiver);
        sendMsg(receiver, "ECHO", payload);
    }

    private void sendShort(int init, int t_init, double weight) {
        if (init == myId) {
            handleShort(init, t_init, weight);
            return;
        }
        String payload = init + " " + t_init + " " + weight;
        Util.println("[P" + myId + "] Šalje SHORT (" + init + ", t=" + t_init + ", w=" + weight + ") prema inicijatoru P" + init);
        sendMsg(init, "SHORT", payload);
    }

    @Override
    public synchronized void handleMsg(Msg m,int src, String tag){
        if(m == null || m.getMessage() == null || tag ==null)return;

        StringTokenizer st = new StringTokenizer(m.getMessage().trim());
        if(!st.hasMoreTokens()) return;

        int init = Integer.parseInt(st.nextToken());
        int t_init = Integer.parseInt(st.nextToken());
        double msgWeight = Double.parseDouble(st.nextToken());

        if(tag.equals("FLOOD")){
            handleFlood(src,init,t_init,msgWeight);
        }else if(tag.equals("ECHO")){
            handleEcho(src,init,t_init,msgWeight);
        }else if (tag.equals("SHORT")){
            handleShort(init,t_init,msgWeight);
        }
    }

    private IntLinkedList copyList(IntLinkedList src){
        IntLinkedList copy = new IntLinkedList();
        for(int i = 0;i<src.size();i++){
            copy.add(src.getEntry(i));
        }
        return copy;
    }
    private synchronized void handleFlood(int j,int init,int t_init,double weight){
        Util.println("[P" + myId + "] Primio FLOOD od P" + j + " za inicijatora P" + init + " (w=" + weight + ")");
        // Slučaj 1 : Valjani FLOOD za novu snimku
        if(LS[init].t < t_init && in.contains(j)){
            LS[init].out = copyList(out);
            LS[init].in = new IntLinkedList();
            LS[init].in.add(j);
            LS[init].t = t_init;
            LS[init].s = wait;

            if(wait){ // cvor je blokiran
                LS[init].p = p;
                if(out.size()>0){
                    double splitW = weight / out.size();
                    for(int idx = 0;idx <out.size();idx++){
                        int k = out.getEntry(idx);
                        sendFlood(myId,init,t_init,splitW,k);
                    }
                }else{ // Lisni blokirani čvor bez izlaznih bridova
                    sendEcho(myId,init,t_init,weight,j);
                    LS[init].in.removeInt(j);

                }

            }else{
                LS[init].p = 0;
                sendEcho(myId,init,t_init,weight,j);
                LS[init].in.removeInt(j);
            }
        }else if (LS[init].t <=t_init && !in.contains(j)){
            sendEcho(myId,init,t_init,weight,j);
        }
        else if(LS[init].t==t_init && in.contains(j)){
            if(!LS[init].s){
                sendEcho(myId,init,t_init,weight,j);
            } else{
                LS[init].in.add(j);
                sendShort(init,t_init,weight);
            }

        }
        else{
            Util.println("[P"+myId+"] Zastarijeli FLOOD ignoriran");

        }
    }
        private synchronized void handleEcho(int j,int init,int t_init, double weight) {
            Util.println("[P" + myId + "] Primio ECHO od P" + j + " za inicijatora P" + init + " (w=" + weight + ")");

            if (LS[init].t > t_init) {
                // Zastarijeli ECHO -> Odbaci
                return;
            }

            if (LS[init].t == t_init) {
                LS[init].out.removeInt(j);

                if (!LS[init].s) { // Ako je čvor već aktivan/reduciran
                    sendShort(init, t_init, weight);
                } else {
                    LS[init].p--;

                    if (LS[init].p == 0) { // Čvor se upravo reducira!
                        LS[init].s = false;

                        if (init == myId) {
                            System.err.println("==================================================");
                            System.err.println("!!! INICIJATOR P" + myId + " JE REDUCIRAN -> NIJE U BLOKADI !!!");
                            System.err.println("==================================================");
                            return;
                        }

                        if (LS[init].in.size() > 0) {
                            double splitW = weight / LS[init].in.size();
                            for (int idx = 0; idx < LS[init].in.size(); idx++) {
                                int k = LS[init].in.getEntry(idx);
                                sendEcho(myId, init, t_init, splitW, k);
                            }
                        } else {
                            sendShort(init, t_init, weight);
                        }
                    } else { // LS[init].p != 0 (Još se nije reducirao)
                        sendShort(init, t_init, weight);
                    }
                }
            }
        }

    private synchronized void handleShort(int init, int t_init, double weight) {
        Util.println("[P" + myId + "] Primio SHORT od poruke (w=" + weight + ")");

        if (t_init < t_block) {
            // Zastarijeli SHORT -> Odbaci
            return;
        }

        if (t_init == t_block) {
            if (!LS[init].s) {
                // Inicijator je već reduciran -> Odbaci
                return;
            } else {
                this.w += weight;
                Util.println("[P" + myId + "] Akumulirana težina na inicijatoru w = " + this.w);

                // Provjera završetka algoritma: težina w == 1.0
                if (Math.abs(this.w - 1.0) < 0.00001) {
                    System.err.println("==================================================");
                    System.err.println("!!! DEADLOCK DETEKTIRAN (P-out-of-Q Model) od strane P" + myId + " !!!");
                    System.err.println("Težina 1.0 skupljena, a inicijator P" + myId + " nije reduciran.");
                    System.err.println("==================================================");
                }
            }
        }
    }




    }

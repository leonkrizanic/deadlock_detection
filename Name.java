import java.net.*;
import java.io.*;
import java.util.*;

public class Name {
    public int insertName(String name, String hostName, int port) throws Exception {
        Socket s = new Socket(Symbols.nameServer, Symbols.ServerPort);
        PrintWriter pout = new PrintWriter(s.getOutputStream());
        BufferedReader din = new BufferedReader(
                new InputStreamReader(s.getInputStream()));
        pout.println("insert " + name + " " + hostName + " " + port);
        pout.flush();
        String reply = din.readLine();
        s.close();
        return Integer.parseInt(reply.trim());
    }

    public PortAddr searchName(String name) throws Exception {
        Socket s = new Socket(Symbols.nameServer, Symbols.ServerPort);
        PrintWriter pout = new PrintWriter(s.getOutputStream());
        BufferedReader din = new BufferedReader(
                new InputStreamReader(s.getInputStream()));
        pout.println("search " + name);
        pout.flush();
        String reply = din.readLine();
        s.close();
        StringTokenizer st = new StringTokenizer(reply);
        int port = Integer.parseInt(st.nextToken());
        String hostName = st.nextToken();
        return new PortAddr(hostName, port);
    }
}
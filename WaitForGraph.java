import java.util.*;

public class WaitForGraph {

    // Pi -> lista procesa koje Pi čeka
    private Map<Integer, List<Integer>> graph = new HashMap<>();

    public synchronized void addEdge(int from, int to) {
        graph.computeIfAbsent(from, k -> new ArrayList<>()).add(to);
    }

    public synchronized void removeEdge(int from, int to) {
        if (graph.containsKey(from)) {
            graph.get(from).remove((Integer) to);
        }
    }

    public synchronized List<Integer> getEdges(int from) {
        return graph.getOrDefault(from, new ArrayList<>());
    }

    // SAMO ZA TESTIRANJE (NE U ALGORITMU)
    public synchronized boolean hasCycle() {
        Set<Integer> visited = new HashSet<>();
        Set<Integer> stack = new HashSet<>();

        for (Integer node : graph.keySet()) {
            if (dfs(node, visited, stack)) return true;
        }
        return false;
    }

    private boolean dfs(int v, Set<Integer> visited, Set<Integer> stack) {
        if (stack.contains(v)) return true;
        if (visited.contains(v)) return false;

        visited.add(v);
        stack.add(v);

        for (Integer n : getEdges(v)) {
            if (dfs(n, visited, stack)) return true;
        }

        stack.remove(v);
        return false;
    }
}
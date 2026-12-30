import java.util.LinkedList;

public class IntLinkedList extends LinkedList<Integer> {  // dodaj generički tip
    public void add(int i) {
        super.add(Integer.valueOf(i));  // umjesto new Integer(i)
    }

    public boolean contains(int i) {
        return super.contains(Integer.valueOf(i));
    }

    public int removeHead() {
        Integer j = super.removeFirst();
        return j.intValue();
    }

    public boolean removeObject(int i) {
        return super.remove(Integer.valueOf(i));
    }
    public boolean removeInt(int i) {
	return super.remove(Integer.valueOf(i));
    }

    public int getEntry(int index) {
        Integer j = super.get(index);
        return j.intValue();
    }
}
package in.xlrrr8.groove;

import java.util.*;

// All calls are on the Android main thread. Keep one entry per song.
final class UpNext {
    private final LinkedList<Long> ids=new LinkedList<>();
    void add(long id,boolean first){
        remove(id);
        if(first)ids.addFirst(id);else ids.addLast(id);
    }
    void remove(long id){ids.remove(Long.valueOf(id));}
    Long take(){return ids.pollFirst();}
    List<Long> snapshot(){return new ArrayList<>(ids);}
    void retain(Set<Long> allowed){ids.retainAll(allowed);}
}

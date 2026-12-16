package in.xlrrr8.groove;
import java.util.*;
public class UpNextTest {
    public static void main(String[] args){
        UpNext q=new UpNext();
        q.add(501,false);q.add(202,false);q.add(401,true);
        if(!q.snapshot().equals(Arrays.asList(401L,501L,202L)))throw new AssertionError();
        q.add(202,true);q.remove(501);q.add(1000,false);
        q.retain(new HashSet<>(Arrays.asList(401L,202L)));
        if(q.take()!=202L||q.take()!=401L||q.take()!=null)throw new AssertionError();
        System.out.println("Queue order, removal, deduplication and rescan passed");
    }
}

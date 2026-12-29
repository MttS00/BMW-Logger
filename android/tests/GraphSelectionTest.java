package it.mappab.logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class GraphSelectionTest {
    private static int passed;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);passed++;}
    static LogData.Row sample(double t,Double rpm,Double temp){return new LogData.Row(t,new Double[]{rpm,temp});}
    public static void main(String[] args) {
        GraphSelection s=new GraphSelection();
        LogData.Row a=sample(100.1,1000.0,90.0), b=sample(100.3,2000.0,null), c=sample(100.9,3000.0,92.0);
        ArrayList<LogData.Row> q=new ArrayList<>(Arrays.asList(a,b,c));
        check(GraphSelection.nearest(q,100.1,100.9,100.29)==1,"nearest exact actual sample");
        check(GraphSelection.nearest(q,100.1,100.9,99)==0,"left clamp");
        check(GraphSelection.nearest(q,100.1,100.9,200)==2,"right clamp");
        check(GraphSelection.nearest(q,100.2,100.8,100.88)==1,"ignore hidden samples");
        check(GraphSelection.nearest(q,100.4,100.8,100.6)==-1,"empty visible interval");
        check(GraphSelection.nearest(Collections.emptyList(),0,1,.5)==-1,"empty dataset");
        check(GraphSelection.nearest(q,100.1,100.9,Double.NaN)==-1,"invalid request");
        check(GraphSelection.nearest(Arrays.asList(sample(2,1.0,1.0),sample(4,2.0,2.0)),2,4,3)==0,"stable tie");
        check(GraphSelection.nearest(Arrays.asList(a,a,b),100.1,100.9,100.1)==0,"duplicate timestamp");
        check(!s.reviewing()&&s.sample()==null,"starts live");
        s.update(q);q.clear();check(s.rows().size()==3,"snapshot owns row list");
        s.select(1);check(s.reviewing()&&s.sample()==b,"selection freezes actual row");
        check(s.sample().values[0]==2000.0&&s.sample().values[1]==null,"synchronized values; null stays null");
        List<LogData.Row> retained=s.rows();
        s.update(Arrays.asList(sample(120,4000.0,100.0),sample(121,5000.0,105.0)));
        check(s.rows()==retained&&s.sample()==b,"acquisition does not overwrite review");
        s.select(2);check(s.sample()==c&&s.sample().values[1]==92.0,"drag updates same frozen snapshot");
        s.select(-1);s.select(999);check(s.sample()==c,"invalid selection does not clear");
        s.resume();check(!s.reviewing()&&s.sample()==null,"return live");
        s.update(Collections.singletonList(sample(121,5000.0,105.0)));
        check(s.rows().size()==1&&s.rows().get(0).t==121,"latest timestamp not rebased");
        s.select(0);s.reset();check(!s.reviewing()&&s.rows().isEmpty(),"new session cannot retain old selection");
        System.out.println("GraphSelectionTest: "+passed+" checks passed");
    }
}

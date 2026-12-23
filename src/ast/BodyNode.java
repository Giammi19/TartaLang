package ast;

import java.util.List;

public class BodyNode extends ASTNode{
    private final List<BodyItem> items;

    public BodyNode(List<BodyItem> items, int line, int col){
        super(line, col);
        this.items = items;
    }
    public List<BodyItem> getItems(){
        return items;
    }
}

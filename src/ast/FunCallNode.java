package ast;

import java.util.List;

public class FunCallNode extends ExprNode{
    private final String name;
    private final List<ExprNode> args;

    public FunCallNode(String name, List<ExprNode> args, int line, int col){
        super(line, col);
        this.name = name;
        this.args = args;
    }

    public String getName(){
        return name;
    }

    public List<ExprNode> getArgs(){
        return args;
    }
}

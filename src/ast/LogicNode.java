package ast;

public class LogicNode extends CondNode{
    private final String op;
    private final CondNode left;
    private final CondNode right;

    public LogicNode(String op, CondNode left, CondNode right, int line, int col){
        super(line, col);
        this.op = op;
        this.left = left;
        this.right = right;
    }

    public String getOp(){
        return op;
    }

    public CondNode getLeft(){
        return left;
    }

    public CondNode getRight(){
        return right;
    }
}
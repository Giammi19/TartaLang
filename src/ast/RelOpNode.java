package ast;

public class RelOpNode extends CondNode{
    private final String op;
    private final ExprNode left;
    private final ExprNode right;

    public RelOpNode(String op, ExprNode left, ExprNode right, int line, int col){
        super(line, col);
        this.op = op;
        this.left = left;
        this.right = right;
    }

    public String getOp(){
        return op;
    }

    public ExprNode getLeft(){
        return left;
    }

    public ExprNode getRight(){
        return right;
    }
}
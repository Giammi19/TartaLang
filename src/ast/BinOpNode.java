package ast;

public class BinOpNode extends ExprNode{
    private final String op;
    private final ExprNode left;
    private final ExprNode right;

    public BinOpNode(ExprNode left, String op, ExprNode right, int line, int col){
        super(line, col);
        this.left = left;
        this.op = op;
        this.right = right;
    }

    public String getOp() {
        return op;
    }

    public ExprNode getLeft() {
        return left;
    }

    public ExprNode getRight() {
        return right;
    }
}


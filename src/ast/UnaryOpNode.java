package ast;

public class UnaryOpNode extends ExprNode{
    private final String op;
    private final ExprNode operand;

    public UnaryOpNode(String op, ExprNode operand, int line, int col){
        super(line, col);
        this.op = op;
        this.operand = operand;
    }

    public String getOp(){
        return op;
    }

    public ExprNode getOperand(){
        return operand;
    }
}
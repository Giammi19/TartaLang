package ast;

public class NotNode extends CondNode{
    private final CondNode operand;

    public NotNode(CondNode operand, int line, int col){
        super(line, col);
        this.operand = operand;
    }

    public CondNode getOperand(){
        return operand;
    }
}
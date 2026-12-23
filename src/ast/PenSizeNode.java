package ast;

public class PenSizeNode extends StmtNode{
    private final ExprNode size;

    public PenSizeNode(ExprNode size, int line, int col){
        super(line, col);
        this.size = size;
    }

    public ExprNode getSize(){
        return size;
    }
}
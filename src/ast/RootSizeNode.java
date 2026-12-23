package ast;

public class RootSizeNode extends StmtNode{
    private final ExprNode size;

    public RootSizeNode(ExprNode size, int line, int col){
        super(line, col);
        this.size = size;
    }

    public ExprNode getSize(){
        return size;
    }
}
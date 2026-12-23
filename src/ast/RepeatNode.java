package ast;

public class RepeatNode extends StmtNode{
    private final ExprNode count;
    private final BlockNode body;

    public RepeatNode(ExprNode count, BlockNode body, int line, int col){
        super(line, col);
        this.count = count;
        this.body = body;
    }

    public ExprNode getCount(){
        return count;
    }

    public BlockNode getBody(){
        return body;
    }
}
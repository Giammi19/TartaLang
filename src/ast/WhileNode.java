package ast;

public class WhileNode extends StmtNode{
    private final CondNode cond;
    private final BlockNode body;

    public WhileNode(CondNode cond, BlockNode body, int line, int col){
        super(line, col);
        this.cond = cond;
        this.body = body;
    }

    public CondNode getCond(){
        return cond;
    }

    public BlockNode getBody(){
        return body;
    }
}
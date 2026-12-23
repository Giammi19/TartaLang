package ast;

public class IfNode extends StmtNode{
    private final CondNode cond;
    private final BlockNode thenBlock;
    private final BlockNode elseBlock;

    public IfNode(CondNode cond, BlockNode thenBlock, BlockNode elseBlock, int line, int col){
        super(line, col);
        this.cond = cond;
        this.thenBlock = thenBlock;
        this.elseBlock = elseBlock;
    }

    public CondNode getCond(){
        return cond;
    }

    public BlockNode getThenBlock(){
        return thenBlock;
    }

    public BlockNode getElseBlock(){
        return elseBlock;
    }
}
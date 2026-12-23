package ast;

import java.util.List;

public class BlockNode extends ASTNode{
    private final List<StmtNode> stmts;

    public BlockNode(List<StmtNode> stmts, int line, int col){
        super(line, col);
        this.stmts = stmts;
    }

    public List<StmtNode> getStmts(){
        return stmts;
    }
}

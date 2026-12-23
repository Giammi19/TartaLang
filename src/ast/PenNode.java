package ast;

public class PenNode extends StmtNode{
    private final boolean down; //down è true per pendown e false per penup

    public PenNode(boolean down, int line, int col){
        super(line, col);
        this.down = down;
    }

    public boolean isDown(){
        return down;
    }
}
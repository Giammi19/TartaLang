grammar TartaLang;

//REGOLE PARSER
program : function+ EOF ;
function : 'func' ID '(' params? ')' (':' type)? body ;
type : 'num' | 'length' | 'angle' ;
params : type ID (',' type ID)* ;
body : '{' (varDecl | stmt)* '}' ;
block : '{' stmt* '}' ;
varDecl : type ID '=' expr ';' ;
stmt : ID '=' expr ';'
| ID '(' args? ')' ';'
| 'if' '(' cond ')' block ('else' block)?
| 'while' '(' cond ')' block
| 'repeat' expr block
| 'move' ('forward' | 'back') expr ';'
| 'turn' ('right' | 'left') expr ';'
| 'color' STRING ';'
| ('penup' | 'pendown') ';'
| 'pensize' expr ';'
| 'rootsize' expr ';'
| 'return' expr? ';'
;
args : expr (',' expr)* ;
cond : andCond ('||' andCond)* ;
andCond : notCond ('&&' notCond)* ;
notCond : '!' notCond
| '(' cond ')'
| expr relop expr
;
relop : '==' | '!=' | '<' | '<=' | '>' | '>=' ;
expr : term (('+' | '-') term)* ;
term : unary (('*' | '/') unary)* ;
unary : '-' unary | primary ;
primary : NUM | ID | ID '(' args? ')' | '(' expr ')' ;

//REGOLE LEXER
FUNC : 'func';
KW_NUM : 'num';
LENGTH : 'length';
ANGLE: 'angle';
IF : 'if';
ELSE : 'else';
WHILE : 'while';
REPEAT : 'repeat';
RETURN : 'return';
MOVE : 'move';
TURN: 'turn';
FORWARD : 'forward';
BACK : 'back';
RIGHT : 'right';
LEFT : 'left';
COLOR : 'color';
PENUP : 'penup';
PENDOWN : 'pendown';
PENSIZE : 'pensize';
ROOTSIZE : 'rootsize';

ID : [a-zA-Z_][a-zA-Z0-9_]* ;
NUM : [0-9]+('.'[0-9]+)?('px'|'rem'|'ch'|'deg'|'rad'|'turn')? ;
STRING : '"'~["\r\n]* '"' ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;
WS : [ \t\r\n]+ -> skip;

//TOKEN PER ERRORI
UNTERM_STRING : '"'~["\r\n]* -> channel(HIDDEN); //Stringa senza " finali
ERROR_CHAR: . ->channel (HIDDEN); //Carattere singolo

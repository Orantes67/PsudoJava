// =====================================================================
//  CLASE TOKEN - Representa una unidad léxica
// =====================================================================
class Token {
    String tipo;
    String lexema;
    int linea;

    public Token(String tipo, String lexema, int linea) {
        this.tipo = tipo;
        this.lexema = lexema;
        this.linea = linea;
    }

    public String toString() {
        return tipo + " ( " + lexema + " ) [linea " + linea + "]";
    }
}

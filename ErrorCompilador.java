// =====================================================================
//  ERROR DEL COMPILADOR
// =====================================================================
class ErrorCompilador {
    String fase;     // "LÉXICO", "SINTÁCTICO", "SEMÁNTICO"
    String mensaje;
    int linea;

    public ErrorCompilador(String fase, String mensaje, int linea) {
        this.fase = fase;
        this.mensaje = mensaje;
        this.linea = linea;
    }

    public String toString() {
        return "[" + fase + "] Linea " + linea + ": " + mensaje;
    }
}

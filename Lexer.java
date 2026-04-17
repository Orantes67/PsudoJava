import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// =====================================================================
//  ANALIZADOR LÉXICO (Lexer)
// =====================================================================
class Lexer {

    private Map<String, String> palabrasReservadas;
    private List<ErrorCompilador> errores;
    private String entrada;
    private int pos;
    private int linea;

    public Lexer() {
        palabrasReservadas = new HashMap<>();
        errores = new ArrayList<>();
        inicializarPalabrasReservadas();
    }

    private void inicializarPalabrasReservadas() {
        // Declaración y asignación
        palabrasReservadas.put("Declarar", "DECLARAR");
        palabrasReservadas.put("Como", "COMO");
        palabrasReservadas.put("Constante", "CONSTANTE");
        palabrasReservadas.put("Establecer", "ESTABLECER");

        // Tipos de datos
        palabrasReservadas.put("Entero", "TIPO_ENTERO");
        palabrasReservadas.put("Decimal", "TIPO_DECIMAL");
        palabrasReservadas.put("Cadena", "TIPO_CADENA");

        // Salida / Entrada
        palabrasReservadas.put("Mostrar", "MOSTRAR");
        palabrasReservadas.put("Leer", "LEER");

        // Condicional
        palabrasReservadas.put("Verificar", "VERIFICAR");
        palabrasReservadas.put("Ejecutar", "EJECUTAR");
        palabrasReservadas.put("EnCasoContrario", "EN_CASO_CONTRARIO");
        palabrasReservadas.put("TerminarVerificacion", "TERMINAR_VERIFICACION");

        // Mientras
        palabrasReservadas.put("Repetir", "REPETIR");
        palabrasReservadas.put("Mientras", "MIENTRAS");
        palabrasReservadas.put("TerminarRepeticion", "TERMINAR_REPETICION");

        // Para
        palabrasReservadas.put("Recorrer", "RECORRER");
        palabrasReservadas.put("AlLlegar", "AL_LLEGAR");
        palabrasReservadas.put("TerminarRecorrido", "TERMINAR_RECORRIDO");

        // Do-While
        palabrasReservadas.put("HastaQue", "HASTA_QUE");

        // Switch
        palabrasReservadas.put("Evaluar", "EVALUAR");
        palabrasReservadas.put("Opcion", "OPCION");
        palabrasReservadas.put("PorOmision", "POR_OMISION");
        palabrasReservadas.put("FinEvaluacion", "FIN_EVALUACION");

        // Operadores lógicos
        palabrasReservadas.put("y", "OP_Y");
        palabrasReservadas.put("o", "OP_O");
        palabrasReservadas.put("no", "OP_NO");

        // Valores booleanos
        palabrasReservadas.put("verdadero", "VERDADERO");
        palabrasReservadas.put("falso", "FALSO");
    }

    public List<ErrorCompilador> getErrores() {
        return errores;
    }

    // ── Método principal de escaneo ──────────────────────────────────
    public List<Token> escanear(String codigo) {
        this.entrada = codigo;
        this.pos = 0;
        this.linea = 1;
        errores.clear();
        List<Token> tokens = new ArrayList<>();

        while (pos < entrada.length()) {
            char c = entrada.charAt(pos);

            if (c == '\n') { linea++; pos++; continue; }
            if (Character.isWhitespace(c)) { pos++; continue; }
            if (esInicioComentario(c)) { saltarComentario(); continue; }
            if (Character.isLetter(c) || c == '_') { tokens.add(escanearIdentificador()); continue; }
            if (Character.isDigit(c)) { tokens.add(escanearNumero()); continue; }
            if (c == '"') { tokens.add(escanearCadena()); continue; }

            Token tokOperador = escanearOperador();
            if (tokOperador != null) {
                tokens.add(tokOperador);
                continue;
            }

            // Carácter no reconocido
            errores.add(new ErrorCompilador("LÉXICO",
                "Caracter no reconocido: '" + c + "'", linea));
            tokens.add(new Token("ERROR", String.valueOf(c), linea));
            pos++;
        }

        tokens.add(new Token("EOF", "", linea));
        return tokens;
    }

    // ── Comentarios ─────────────────────────────────────────────────
    private boolean esInicioComentario(char c) {
        return c == '/' && pos + 1 < entrada.length() && entrada.charAt(pos + 1) == '/';
    }

    private void saltarComentario() {
        while (pos < entrada.length() && entrada.charAt(pos) != '\n') {
            pos++;
        }
    }

    // ── Identificadores y palabras reservadas ───────────────────────
    private Token escanearIdentificador() {
        int inicio = pos;
        pos++;
        while (pos < entrada.length()) {
            char c = entrada.charAt(pos);
            if (Character.isLetterOrDigit(c) || c == '_') {
                pos++;
            } else {
                break;
            }
        }
        String lexema = entrada.substring(inicio, pos);
        if (palabrasReservadas.containsKey(lexema)) {
            return new Token(palabrasReservadas.get(lexema), lexema, linea);
        }
        return new Token("ID", lexema, linea);
    }

    // ── Números (enteros y decimales) ───────────────────────────────
    private Token escanearNumero() {
        int inicio = pos;
        pos++;
        while (pos < entrada.length() && Character.isDigit(entrada.charAt(pos))) {
            pos++;
        }
        boolean esDecimal = false;
        if (pos < entrada.length() && entrada.charAt(pos) == '.') {
            pos++;
            if (pos < entrada.length() && Character.isDigit(entrada.charAt(pos))) {
                esDecimal = true;
                while (pos < entrada.length() && Character.isDigit(entrada.charAt(pos))) {
                    pos++;
                }
            } else {
                String lexErr = entrada.substring(inicio, pos);
                errores.add(new ErrorCompilador("LÉXICO",
                    "Numero decimal incompleto: '" + lexErr + "'", linea));
                return new Token("ERROR", lexErr, linea);
            }
        }
        String lexema = entrada.substring(inicio, pos);
        return esDecimal
            ? new Token("NUM_DECIMAL", lexema, linea)
            : new Token("NUM_ENTERO", lexema, linea);
    }

    // ── Cadenas de texto entre comillas dobles ──────────────────────
    private Token escanearCadena() {
        int inicio = pos;
        pos++; // saltar comilla de apertura
        boolean cerrada = false;
        while (pos < entrada.length()) {
            if (entrada.charAt(pos) == '"') {
                cerrada = true;
                pos++;
                break;
            }
            if (entrada.charAt(pos) == '\n') {
                linea++;
            }
            pos++;
        }
        if (!cerrada) {
            errores.add(new ErrorCompilador("LÉXICO",
                "Cadena de texto sin cerrar", linea));
            return new Token("ERROR", entrada.substring(inicio), linea);
        }
        String contenido = entrada.substring(inicio + 1, pos - 1);
        return new Token("CADENA_LIT", contenido, linea);
    }

    // ── Operadores y delimitadores ──────────────────────────────────
    private Token escanearOperador() {
        // Operadores de dos caracteres
        if (pos + 1 < entrada.length()) {
            String dos = entrada.substring(pos, pos + 2);
            switch (dos) {
                case "==": pos += 2; return new Token("OP_IGUAL", "==", linea);
                case "!=": pos += 2; return new Token("OP_DIFERENTE", "!=", linea);
                case ">=": pos += 2; return new Token("OP_MAYOR_IGUAL", ">=", linea);
                case "<=": pos += 2; return new Token("OP_MENOR_IGUAL", "<=", linea);
            }
        }

        // Operadores y delimitadores de un carácter
        char c = entrada.charAt(pos);
        switch (c) {
            case '+': pos++; return new Token("OP_SUMA", "+", linea);
            case '-': pos++; return new Token("OP_RESTA", "-", linea);
            case '*': pos++; return new Token("OP_MULT", "*", linea);
            case '/': pos++; return new Token("OP_DIV", "/", linea);
            case '=': pos++; return new Token("OP_ASIGNA", "=", linea);
            case '>': pos++; return new Token("OP_MAYOR", ">", linea);
            case '<': pos++; return new Token("OP_MENOR", "<", linea);
            case '(': pos++; return new Token("PAREN_IZQ", "(", linea);
            case ')': pos++; return new Token("PAREN_DER", ")", linea);
            case ';': pos++; return new Token("PUNTO_COMA", ";", linea);
            case ':': pos++; return new Token("DOS_PUNTOS", ":", linea);
        }

        return null;
    }
}

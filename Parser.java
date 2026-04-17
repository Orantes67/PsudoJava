import java.util.ArrayList;
import java.util.List;

// =====================================================================
//  ANALIZADOR SINTÁCTICO (Parser) - Descendente Recursivo
//  Construye el Árbol Sintáctico Abstracto (AST)
// =====================================================================
class Parser {

    private List<Token> tokens;
    private int pos;
    private List<ErrorCompilador> errores;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.pos = 0;
        this.errores = new ArrayList<>();
    }

    public List<ErrorCompilador> getErrores() {
        return errores;
    }

    private Token actual() {
        if (pos < tokens.size()) return tokens.get(pos);
        return tokens.get(tokens.size() - 1); // EOF
    }

    private Token consumir() {
        Token t = tokens.get(pos);
        pos++;
        return t;
    }

    private Token esperar(String tipo) {
        Token t = actual();
        if (t.tipo.equals(tipo)) {
            return consumir();
        }
        errores.add(new ErrorCompilador("SINTÁCTICO",
            "Se esperaba " + tipo + " pero se encontro " + t.tipo + " ('" + t.lexema + "')",
            t.linea));
        return t;
    }

    // ── Verificar si el token actual es un terminador ───────────────
    private boolean esTerminador(String... terminadores) {
        for (String term : terminadores) {
            if (actual().tipo.equals(term)) return true;
        }
        return false;
    }

    // ── Parsear bloque de sentencias hasta un terminador ────────────
    private NodoAST parsearBloque(String nombreBloque, String... terminadores) {
        NodoAST bloque = new NodoAST("BLOQUE", nombreBloque, actual().linea);
        while (!esTerminador(terminadores) && !actual().tipo.equals("EOF")) {
            NodoAST sent = parsearSentencia();
            if (sent != null) {
                bloque.agregarHijo(sent);
            } else {
                break;
            }
        }
        return bloque;
    }

    // ── <programa> ::= { <sentencia> } ──────────────────────────────
    public NodoAST parsearPrograma() {
        NodoAST programa = new NodoAST("PROGRAMA", "programa", 1);
        while (!actual().tipo.equals("EOF")) {
            NodoAST sent = parsearSentencia();
            if (sent != null) {
                programa.agregarHijo(sent);
            } else {
                Token t = actual();
                if (!t.tipo.equals("EOF")) {
                    errores.add(new ErrorCompilador("SINTÁCTICO",
                        "Sentencia no reconocida: '" + t.lexema + "'", t.linea));
                    consumir();
                }
            }
        }
        return programa;
    }

    // ── <sentencia> ─────────────────────────────────────────────────
    private NodoAST parsearSentencia() {
        switch (actual().tipo) {
            case "DECLARAR":    return parsearDeclaracion();
            case "ESTABLECER":  return parsearAsignacion();
            case "MOSTRAR":     return parsearMostrar();
            case "LEER":        return parsearLeer();
            case "VERIFICAR":   return parsearVerificacion();
            case "REPETIR":     return parsearMientras();
            case "RECORRER":    return parsearRecorrer();
            case "EJECUTAR":    return parsearEjecutarHasta();
            case "EVALUAR":     return parsearEvaluar();
            default:            return null;
        }
    }

    // ── <declaracion> ───────────────────────────────────────────────
    // Declarar x Como Entero ;
    // Declarar PI Como Constante Decimal = 3.14 ;
    private NodoAST parsearDeclaracion() {
        Token tokDeclarar = esperar("DECLARAR");
        NodoAST nodo = new NodoAST("DECLARACION", "", tokDeclarar.linea);

        Token tokId = esperar("ID");
        NodoAST nodoId = new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea);

        esperar("COMO");

        boolean esConstante = false;
        if (actual().tipo.equals("CONSTANTE")) {
            consumir();
            esConstante = true;
        }

        Token tokTipo = actual();
        String tipoDato = "";
        if (tokTipo.tipo.equals("TIPO_ENTERO") || tokTipo.tipo.equals("TIPO_DECIMAL")
                || tokTipo.tipo.equals("TIPO_CADENA")) {
            tipoDato = tokTipo.lexema;
            consumir();
        } else {
            errores.add(new ErrorCompilador("SINTÁCTICO",
                "Se esperaba un tipo de dato (Entero, Decimal, Cadena)", tokTipo.linea));
        }

        nodo.valor = tipoDato;
        nodo.esConstante = esConstante;
        nodo.agregarHijo(nodoId); // hijo 0: identificador

        if (esConstante || actual().tipo.equals("OP_ASIGNA")) {
            esperar("OP_ASIGNA");
            NodoAST expr = parsearExpresion();
            nodo.agregarHijo(expr); // hijo 1: expresión de valor
        }

        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <asignacion> ────────────────────────────────────────────────
    // Establecer x = 10 + 5 ;
    private NodoAST parsearAsignacion() {
        Token tokEst = esperar("ESTABLECER");
        NodoAST nodo = new NodoAST("ASIGNACION", "", tokEst.linea);

        Token tokId = esperar("ID");
        NodoAST nodoId = new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea);
        nodo.agregarHijo(nodoId); // hijo 0: identificador

        esperar("OP_ASIGNA");

        NodoAST expr = parsearExpresion();
        nodo.agregarHijo(expr);   // hijo 1: expresión

        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <mostrar> ───────────────────────────────────────────────────
    private NodoAST parsearMostrar() {
        Token tokMostrar = esperar("MOSTRAR");
        NodoAST nodo = new NodoAST("MOSTRAR", "", tokMostrar.linea);
        nodo.agregarHijo(parsearExpresion());
        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <leer> ──────────────────────────────────────────────────────
    private NodoAST parsearLeer() {
        Token tokLeer = esperar("LEER");
        NodoAST nodo = new NodoAST("LEER", "", tokLeer.linea);

        Token tokId = esperar("ID");
        nodo.agregarHijo(new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea));

        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <verificacion> (if-else) ────────────────────────────────────
    private NodoAST parsearVerificacion() {
        Token tokVer = esperar("VERIFICAR");
        NodoAST nodo = new NodoAST("VERIFICACION", "", tokVer.linea);

        nodo.agregarHijo(parsearExprLogica()); // hijo 0: condición
        esperar("EJECUTAR");

        // Bloque verdadero
        nodo.agregarHijo(parsearBloque("verdadero",
            "EN_CASO_CONTRARIO", "TERMINAR_VERIFICACION")); // hijo 1

        // Bloque falso (opcional)
        if (actual().tipo.equals("EN_CASO_CONTRARIO")) {
            consumir();
            nodo.agregarHijo(parsearBloque("falso",
                "TERMINAR_VERIFICACION")); // hijo 2
        }

        esperar("TERMINAR_VERIFICACION");
        return nodo;
    }

    // ── <mientras> ──────────────────────────────────────────────────
    private NodoAST parsearMientras() {
        Token tokRep = esperar("REPETIR");
        esperar("MIENTRAS");
        NodoAST nodo = new NodoAST("MIENTRAS", "", tokRep.linea);

        nodo.agregarHijo(parsearExprLogica()); // hijo 0: condición
        nodo.agregarHijo(parsearBloque("cuerpo", "TERMINAR_REPETICION")); // hijo 1

        esperar("TERMINAR_REPETICION");
        return nodo;
    }

    // ── <recorrer> (for) ────────────────────────────────────────────
    private NodoAST parsearRecorrer() {
        Token tokRec = esperar("RECORRER");
        NodoAST nodo = new NodoAST("RECORRER", "", tokRec.linea);

        Token tokId = esperar("ID");
        nodo.agregarHijo(new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea)); // hijo 0

        esperar("OP_ASIGNA");
        nodo.agregarHijo(parsearExpresion()); // hijo 1: valor inicial

        esperar("AL_LLEGAR");
        nodo.agregarHijo(parsearExpresion()); // hijo 2: valor final

        nodo.agregarHijo(parsearBloque("cuerpo", "TERMINAR_RECORRIDO")); // hijo 3

        esperar("TERMINAR_RECORRIDO");
        return nodo;
    }

    // ── <ejecutar_hasta> (do-while) ─────────────────────────────────
    private NodoAST parsearEjecutarHasta() {
        Token tokEjec = esperar("EJECUTAR");
        NodoAST nodo = new NodoAST("EJECUTAR_HASTA", "", tokEjec.linea);

        nodo.agregarHijo(parsearBloque("cuerpo", "HASTA_QUE")); // hijo 0

        esperar("HASTA_QUE");
        nodo.agregarHijo(parsearExprLogica()); // hijo 1: condición

        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <evaluar> (switch) ──────────────────────────────────────────
    private NodoAST parsearEvaluar() {
        Token tokEval = esperar("EVALUAR");
        NodoAST nodo = new NodoAST("EVALUAR", "", tokEval.linea);

        Token tokId = esperar("ID");
        nodo.agregarHijo(new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea)); // hijo 0

        while (actual().tipo.equals("OPCION")) {
            consumir();
            NodoAST opcion = new NodoAST("OPCION", "", actual().linea);
            opcion.agregarHijo(parsearExpresion()); // hijo 0 de opcion: valor
            esperar("DOS_PUNTOS");
            opcion.agregarHijo(parsearBloque("opcion",
                "OPCION", "POR_OMISION", "FIN_EVALUACION")); // hijo 1 de opcion
            nodo.agregarHijo(opcion);
        }

        if (actual().tipo.equals("POR_OMISION")) {
            consumir();
            esperar("DOS_PUNTOS");
            NodoAST porOmision = new NodoAST("POR_OMISION", "", actual().linea);
            porOmision.agregarHijo(parsearBloque("por_omision", "FIN_EVALUACION"));
            nodo.agregarHijo(porOmision);
        }

        esperar("FIN_EVALUACION");
        return nodo;
    }

    // ── Expresiones lógicas ─────────────────────────────────────────
    // <expr_logica> ::= <expr_rel> { ("y" | "o") <expr_rel> }
    private NodoAST parsearExprLogica() {
        if (actual().tipo.equals("OP_NO")) {
            Token tokNo = consumir();
            NodoAST nodo = new NodoAST("NEGACION", "no", tokNo.linea);
            nodo.agregarHijo(parsearExprLogica());
            return nodo;
        }

        NodoAST izq = parsearExprRelacional();

        while (actual().tipo.equals("OP_Y") || actual().tipo.equals("OP_O")) {
            Token tokOp = consumir();
            NodoAST der = parsearExprRelacional();
            NodoAST nodo = new NodoAST("EXPR_LOG", tokOp.lexema, tokOp.linea);
            nodo.agregarHijo(izq);
            nodo.agregarHijo(der);
            izq = nodo;
        }

        return izq;
    }

    // ── Expresiones relacionales ────────────────────────────────────
    private NodoAST parsearExprRelacional() {
        NodoAST izq = parsearExpresion();

        switch (actual().tipo) {
            case "OP_MAYOR": case "OP_MENOR":
            case "OP_MAYOR_IGUAL": case "OP_MENOR_IGUAL":
            case "OP_IGUAL": case "OP_DIFERENTE":
                Token tokOp = consumir();
                NodoAST der = parsearExpresion();
                NodoAST nodo = new NodoAST("EXPR_REL", tokOp.lexema, tokOp.linea);
                nodo.agregarHijo(izq);
                nodo.agregarHijo(der);
                return nodo;
            default:
                return izq;
        }
    }

    // ── <expresion> ::= <termino> { ("+" | "-") <termino> } ────────
    private NodoAST parsearExpresion() {
        NodoAST izq = parsearTermino();

        while (actual().tipo.equals("OP_SUMA") || actual().tipo.equals("OP_RESTA")) {
            Token tokOp = consumir();
            NodoAST der = parsearTermino();
            NodoAST nodo = new NodoAST("EXPR_BIN", tokOp.lexema, tokOp.linea);
            nodo.agregarHijo(izq);
            nodo.agregarHijo(der);
            izq = nodo;
        }

        return izq;
    }

    // ── <termino> ::= <factor> { ("*" | "/") <factor> } ────────────
    private NodoAST parsearTermino() {
        NodoAST izq = parsearFactor();

        while (actual().tipo.equals("OP_MULT") || actual().tipo.equals("OP_DIV")) {
            Token tokOp = consumir();
            NodoAST der = parsearFactor();
            NodoAST nodo = new NodoAST("EXPR_BIN", tokOp.lexema, tokOp.linea);
            nodo.agregarHijo(izq);
            nodo.agregarHijo(der);
            izq = nodo;
        }

        return izq;
    }

    // ── <factor> ::= NUM | ID | CADENA | "(" <expresion> ")" ───────
    private NodoAST parsearFactor() {
        Token t = actual();

        switch (t.tipo) {
            case "NUM_ENTERO":
                consumir();
                return new NodoAST("NUMERO", t.lexema, t.linea);
            case "NUM_DECIMAL":
                consumir();
                return new NodoAST("DECIMAL_LIT", t.lexema, t.linea);
            case "CADENA_LIT":
                consumir();
                return new NodoAST("CADENA", t.lexema, t.linea);
            case "ID":
                consumir();
                return new NodoAST("IDENTIFICADOR", t.lexema, t.linea);
            case "PAREN_IZQ":
                consumir();
                NodoAST expr = parsearExpresion();
                esperar("PAREN_DER");
                return expr;
            default:
                errores.add(new ErrorCompilador("SINTÁCTICO",
                    "Factor no valido: '" + t.lexema + "'", t.linea));
                consumir();
                return new NodoAST("ERROR", t.lexema, t.linea);
        }
    }
}

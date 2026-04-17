// ╔══════════════════════════════════════════════════════════════════════════╗
// ║  COMPILADOR PSEUDOJAVA - Lenguaje en Español                           ║
// ║  Materia: Compiladores e Intérpretes                                   ║
// ║  Fases: Léxico → Sintáctico → Semántico → Código Intermedio → Objeto  ║
// ╚══════════════════════════════════════════════════════════════════════════╝
//
// ==================== GRAMÁTICA FORMAL (EBNF) ====================
//
// <programa>       ::= { <sentencia> }
//
// <sentencia>      ::= <declaracion>
//                     | <asignacion>
//                     | <mostrar>
//                     | <leer>
//                     | <verificacion>
//                     | <mientras>
//                     | <recorrer>
//                     | <ejecutar_hasta>
//                     | <evaluar>
//
// <declaracion>    ::= "Declarar" <identificador> "Como" <tipo> ";"
//                     | "Declarar" <identificador> "Como" "Constante" <tipo> "=" <expresion> ";"
//
// <tipo>           ::= "Entero" | "Decimal" | "Cadena"
//
// <asignacion>     ::= "Establecer" <identificador> "=" <expresion> ";"
//
// <mostrar>        ::= "Mostrar" <expresion> ";"
//
// <leer>           ::= "Leer" <identificador> ";"
//
// <verificacion>   ::= "Verificar" <expr_logica> "Ejecutar"
//                         { <sentencia> }
//                       [ "EnCasoContrario"
//                         { <sentencia> } ]
//                       "TerminarVerificacion"
//
// <mientras>       ::= "Repetir" "Mientras" <expr_logica>
//                         { <sentencia> }
//                       "TerminarRepeticion"
//
// <recorrer>       ::= "Recorrer" <identificador> "=" <expresion> "AlLlegar" <expresion>
//                         { <sentencia> }
//                       "TerminarRecorrido"
//
// <ejecutar_hasta> ::= "Ejecutar"
//                         { <sentencia> }
//                       "HastaQue" <expr_logica> ";"
//
// <evaluar>        ::= "Evaluar" <identificador>
//                         { "Opcion" <expresion> ":"
//                             { <sentencia> } }
//                         [ "PorOmision" ":"
//                             { <sentencia> } ]
//                       "FinEvaluacion"
//
// <expr_logica>    ::= <expr_rel> { ("y" | "o") <expr_rel> }
//
// <expr_rel>       ::= <expresion> <op_relacional> <expresion>
//                     | "no" <expr_logica>
//
// <op_relacional>  ::= ">" | "<" | ">=" | "<=" | "==" | "!="
//
// <expresion>      ::= <termino> { ("+" | "-") <termino> }
//
// <termino>        ::= <factor> { ("*" | "/") <factor> }
//
// <factor>         ::= <numero_entero>
//                     | <numero_decimal>
//                     | <cadena_literal>
//                     | <identificador>
//                     | "(" <expresion> ")"
//
// ================================================================

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Stack;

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

// =====================================================================
//  NODOS DEL AST (Árbol Sintáctico Abstracto)
// =====================================================================
class NodoAST {
    String tipo;       // "PROGRAMA", "DECLARACION", "ASIGNACION", "MOSTRAR",
                       // "VERIFICACION", "MIENTRAS", "RECORRER", "EJECUTAR_HASTA",
                       // "EVALUAR", "OPCION", "POR_OMISION",
                       // "EXPR_BIN", "EXPR_REL", "EXPR_LOG", "NEGACION",
                       // "NUMERO", "DECIMAL", "CADENA", "IDENTIFICADOR"
    String valor;      // operador, nombre, valor literal
    String tipoDato;   // para semántico: "Entero", "Decimal", "Cadena"
    boolean esConstante;
    List<NodoAST> hijos;
    int linea;

    public NodoAST(String tipo, String valor, int linea) {
        this.tipo = tipo;
        this.valor = valor;
        this.linea = linea;
        this.hijos = new ArrayList<NodoAST>();
        this.esConstante = false;
    }

    public void agregarHijo(NodoAST hijo) {
        hijos.add(hijo);
    }
}

// =====================================================================
//  SÍMBOLO - Entrada en la tabla de símbolos
// =====================================================================
class Simbolo {
    String nombre;
    String tipoDato;    // "Entero", "Decimal", "Cadena"
    boolean esConstante;
    boolean inicializado;
    int lineaDeclaracion;
    int direccion;

    public Simbolo(String nombre, String tipoDato, boolean esConstante, int lineaDecl, int direccion) {
        this.nombre = nombre;
        this.tipoDato = tipoDato;
        this.esConstante = esConstante;
        this.inicializado = false;
        this.lineaDeclaracion = lineaDecl;
        this.direccion = direccion;
    }
}

// =====================================================================
//  CUÁDRUPLA - Instrucción de código intermedio
// =====================================================================
class Cuadrupla {
    int id;
    String operador;
    String arg1;
    String arg2;
    String resultado;

    public Cuadrupla(int id, String operador, String arg1, String arg2, String resultado) {
        this.id = id;
        this.operador = operador;
        this.arg1 = arg1;
        this.arg2 = arg2;
        this.resultado = resultado;
    }
}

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
        palabrasReservadas = new HashMap<String, String>();
        errores = new ArrayList<ErrorCompilador>();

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

        // Valores booleanos (para condiciones)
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
        List<Token> tokens = new ArrayList<Token>();

        while (pos < entrada.length()) {
            char c = entrada.charAt(pos);

            // Saltos de línea
            if (c == '\n') {
                linea++;
                pos++;
                continue;
            }

            // Espacios en blanco
            if (Character.isWhitespace(c)) {
                pos++;
                continue;
            }

            // Comentarios de una línea: // ...
            if (c == '/' && pos + 1 < entrada.length() && entrada.charAt(pos + 1) == '/') {
                while (pos < entrada.length() && entrada.charAt(pos) != '\n') {
                    pos++;
                }
                continue;
            }

            // Identificadores y palabras reservadas
            if (Character.isLetter(c) || c == '_') {
                int inicio = pos;
                pos++;
                while (pos < entrada.length()) {
                    char c2 = entrada.charAt(pos);
                    if (Character.isLetterOrDigit(c2) || c2 == '_') {
                        pos++;
                    } else {
                        break;
                    }
                }
                String lexema = entrada.substring(inicio, pos);
                if (palabrasReservadas.containsKey(lexema)) {
                    tokens.add(new Token(palabrasReservadas.get(lexema), lexema, linea));
                } else {
                    tokens.add(new Token("ID", lexema, linea));
                }
                continue;
            }

            // Números (enteros y decimales)
            if (Character.isDigit(c)) {
                int inicio = pos;
                pos++;
                while (pos < entrada.length() && Character.isDigit(entrada.charAt(pos))) {
                    pos++;
                }
                boolean esDecimal = false;
                if (pos < entrada.length() && entrada.charAt(pos) == '.') {
                    int posPunto = pos;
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
                        tokens.add(new Token("ERROR", lexErr, linea));
                        continue;
                    }
                }
                String lexema = entrada.substring(inicio, pos);
                if (esDecimal) {
                    tokens.add(new Token("NUM_DECIMAL", lexema, linea));
                } else {
                    tokens.add(new Token("NUM_ENTERO", lexema, linea));
                }
                continue;
            }

            // Cadenas de texto entre comillas dobles
            if (c == '"') {
                int inicio = pos;
                pos++; // saltar la comilla de apertura
                boolean cerrada = false;
                while (pos < entrada.length()) {
                    if (entrada.charAt(pos) == '"') {
                        cerrada = true;
                        pos++; // saltar la comilla de cierre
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
                    tokens.add(new Token("ERROR", entrada.substring(inicio), linea));
                } else {
                    // Extraer contenido sin las comillas
                    String contenido = entrada.substring(inicio + 1, pos - 1);
                    tokens.add(new Token("CADENA_LIT", contenido, linea));
                }
                continue;
            }

            // Operadores de dos caracteres
            if (pos + 1 < entrada.length()) {
                String dos = entrada.substring(pos, pos + 2);
                if (dos.equals("==")) {
                    tokens.add(new Token("OP_IGUAL", "==", linea));
                    pos += 2;
                    continue;
                }
                if (dos.equals("!=")) {
                    tokens.add(new Token("OP_DIFERENTE", "!=", linea));
                    pos += 2;
                    continue;
                }
                if (dos.equals(">=")) {
                    tokens.add(new Token("OP_MAYOR_IGUAL", ">=", linea));
                    pos += 2;
                    continue;
                }
                if (dos.equals("<=")) {
                    tokens.add(new Token("OP_MENOR_IGUAL", "<=", linea));
                    pos += 2;
                    continue;
                }
            }

            // Operadores y delimitadores de un carácter
            if (c == '+') { tokens.add(new Token("OP_SUMA", "+", linea)); pos++; continue; }
            if (c == '-') { tokens.add(new Token("OP_RESTA", "-", linea)); pos++; continue; }
            if (c == '*') { tokens.add(new Token("OP_MULT", "*", linea)); pos++; continue; }
            if (c == '/') { tokens.add(new Token("OP_DIV", "/", linea)); pos++; continue; }
            if (c == '=') { tokens.add(new Token("OP_ASIGNA", "=", linea)); pos++; continue; }
            if (c == '>') { tokens.add(new Token("OP_MAYOR", ">", linea)); pos++; continue; }
            if (c == '<') { tokens.add(new Token("OP_MENOR", "<", linea)); pos++; continue; }
            if (c == '(') { tokens.add(new Token("PAREN_IZQ", "(", linea)); pos++; continue; }
            if (c == ')') { tokens.add(new Token("PAREN_DER", ")", linea)); pos++; continue; }
            if (c == ';') { tokens.add(new Token("PUNTO_COMA", ";", linea)); pos++; continue; }
            if (c == ':') { tokens.add(new Token("DOS_PUNTOS", ":", linea)); pos++; continue; }

            // Carácter no reconocido
            errores.add(new ErrorCompilador("LÉXICO",
                "Caracter no reconocido: '" + c + "'", linea));
            tokens.add(new Token("ERROR", String.valueOf(c), linea));
            pos++;
        }

        // Token de fin de archivo
        tokens.add(new Token("EOF", "", linea));
        return tokens;
    }
}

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
        this.errores = new ArrayList<ErrorCompilador>();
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

    // ── <programa> ::= { <sentencia> } ──────────────────────────────
    public NodoAST parsearPrograma() {
        NodoAST programa = new NodoAST("PROGRAMA", "programa", 1);
        while (!actual().tipo.equals("EOF")) {
            NodoAST sent = parsearSentencia();
            if (sent != null) {
                programa.agregarHijo(sent);
            } else {
                // Recuperación: saltar un token desconocido para evitar ciclo infinito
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
        Token t = actual();

        if (t.tipo.equals("DECLARAR")) {
            return parsearDeclaracion();
        }
        if (t.tipo.equals("ESTABLECER")) {
            return parsearAsignacion();
        }
        if (t.tipo.equals("MOSTRAR")) {
            return parsearMostrar();
        }
        if (t.tipo.equals("LEER")) {
            return parsearLeer();
        }
        if (t.tipo.equals("VERIFICAR")) {
            return parsearVerificacion();
        }
        if (t.tipo.equals("REPETIR")) {
            return parsearMientras();
        }
        if (t.tipo.equals("RECORRER")) {
            return parsearRecorrer();
        }
        if (t.tipo.equals("EJECUTAR")) {
            return parsearEjecutarHasta();
        }
        if (t.tipo.equals("EVALUAR")) {
            return parsearEvaluar();
        }

        return null;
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

        // Si es constante, requiere inicialización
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
    // Mostrar "Hola" ;
    // Mostrar x + 1 ;
    private NodoAST parsearMostrar() {
        Token tokMostrar = esperar("MOSTRAR");
        NodoAST nodo = new NodoAST("MOSTRAR", "", tokMostrar.linea);

        NodoAST expr = parsearExpresion();
        nodo.agregarHijo(expr);

        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <leer> ──────────────────────────────────────────────────────
    // Leer variable ;
    private NodoAST parsearLeer() {
        Token tokLeer = esperar("LEER");
        NodoAST nodo = new NodoAST("LEER", "", tokLeer.linea);

        Token tokId = esperar("ID");
        NodoAST nodoId = new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea);
        nodo.agregarHijo(nodoId); // hijo 0: variable destino

        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <verificacion> (if-else) ────────────────────────────────────
    // Verificar x > 5 Ejecutar
    //     sentencias
    // EnCasoContrario
    //     sentencias
    // TerminarVerificacion
    private NodoAST parsearVerificacion() {
        Token tokVer = esperar("VERIFICAR");
        NodoAST nodo = new NodoAST("VERIFICACION", "", tokVer.linea);

        NodoAST condicion = parsearExprLogica();
        nodo.agregarHijo(condicion); // hijo 0: condición

        esperar("EJECUTAR");

        // Bloque verdadero
        NodoAST bloqueTrue = new NodoAST("BLOQUE", "verdadero", actual().linea);
        while (!actual().tipo.equals("EN_CASO_CONTRARIO")
                && !actual().tipo.equals("TERMINAR_VERIFICACION")
                && !actual().tipo.equals("EOF")) {
            NodoAST sent = parsearSentencia();
            if (sent != null) {
                bloqueTrue.agregarHijo(sent);
            } else {
                break;
            }
        }
        nodo.agregarHijo(bloqueTrue); // hijo 1: bloque verdadero

        // Bloque falso (opcional)
        if (actual().tipo.equals("EN_CASO_CONTRARIO")) {
            consumir();
            NodoAST bloqueFalse = new NodoAST("BLOQUE", "falso", actual().linea);
            while (!actual().tipo.equals("TERMINAR_VERIFICACION")
                    && !actual().tipo.equals("EOF")) {
                NodoAST sent = parsearSentencia();
                if (sent != null) {
                    bloqueFalse.agregarHijo(sent);
                } else {
                    break;
                }
            }
            nodo.agregarHijo(bloqueFalse); // hijo 2: bloque falso
        }

        esperar("TERMINAR_VERIFICACION");
        return nodo;
    }

    // ── <mientras> ──────────────────────────────────────────────────
    // Repetir Mientras x < 10
    //     sentencias
    // TerminarRepeticion
    private NodoAST parsearMientras() {
        Token tokRep = esperar("REPETIR");
        esperar("MIENTRAS");
        NodoAST nodo = new NodoAST("MIENTRAS", "", tokRep.linea);

        NodoAST condicion = parsearExprLogica();
        nodo.agregarHijo(condicion); // hijo 0: condición

        NodoAST bloque = new NodoAST("BLOQUE", "cuerpo", actual().linea);
        while (!actual().tipo.equals("TERMINAR_REPETICION")
                && !actual().tipo.equals("EOF")) {
            NodoAST sent = parsearSentencia();
            if (sent != null) {
                bloque.agregarHijo(sent);
            } else {
                break;
            }
        }
        nodo.agregarHijo(bloque); // hijo 1: cuerpo

        esperar("TERMINAR_REPETICION");
        return nodo;
    }

    // ── <recorrer> (for) ────────────────────────────────────────────
    // Recorrer i = 1 AlLlegar 10
    //     sentencias
    // TerminarRecorrido
    private NodoAST parsearRecorrer() {
        Token tokRec = esperar("RECORRER");
        NodoAST nodo = new NodoAST("RECORRER", "", tokRec.linea);

        Token tokId = esperar("ID");
        NodoAST nodoId = new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea);
        nodo.agregarHijo(nodoId); // hijo 0: variable

        esperar("OP_ASIGNA");

        NodoAST inicio = parsearExpresion();
        nodo.agregarHijo(inicio); // hijo 1: valor inicial

        esperar("AL_LLEGAR");

        NodoAST fin = parsearExpresion();
        nodo.agregarHijo(fin);    // hijo 2: valor final

        NodoAST bloque = new NodoAST("BLOQUE", "cuerpo", actual().linea);
        while (!actual().tipo.equals("TERMINAR_RECORRIDO")
                && !actual().tipo.equals("EOF")) {
            NodoAST sent = parsearSentencia();
            if (sent != null) {
                bloque.agregarHijo(sent);
            } else {
                break;
            }
        }
        nodo.agregarHijo(bloque); // hijo 3: cuerpo

        esperar("TERMINAR_RECORRIDO");
        return nodo;
    }

    // ── <ejecutar_hasta> (do-while) ─────────────────────────────────
    // Ejecutar
    //     sentencias
    // HastaQue x >= 10 ;
    private NodoAST parsearEjecutarHasta() {
        Token tokEjec = esperar("EJECUTAR");
        NodoAST nodo = new NodoAST("EJECUTAR_HASTA", "", tokEjec.linea);

        NodoAST bloque = new NodoAST("BLOQUE", "cuerpo", actual().linea);
        while (!actual().tipo.equals("HASTA_QUE")
                && !actual().tipo.equals("EOF")) {
            NodoAST sent = parsearSentencia();
            if (sent != null) {
                bloque.agregarHijo(sent);
            } else {
                break;
            }
        }
        nodo.agregarHijo(bloque); // hijo 0: cuerpo

        esperar("HASTA_QUE");

        NodoAST condicion = parsearExprLogica();
        nodo.agregarHijo(condicion); // hijo 1: condición

        esperar("PUNTO_COMA");
        return nodo;
    }

    // ── <evaluar> (switch) ──────────────────────────────────────────
    // Evaluar x
    //     Opcion 1:
    //         sentencias
    //     Opcion 2:
    //         sentencias
    //     PorOmision:
    //         sentencias
    // FinEvaluacion
    private NodoAST parsearEvaluar() {
        Token tokEval = esperar("EVALUAR");
        NodoAST nodo = new NodoAST("EVALUAR", "", tokEval.linea);

        Token tokId = esperar("ID");
        NodoAST nodoId = new NodoAST("IDENTIFICADOR", tokId.lexema, tokId.linea);
        nodo.agregarHijo(nodoId); // hijo 0: variable

        while (actual().tipo.equals("OPCION")) {
            consumir();
            NodoAST opcion = new NodoAST("OPCION", "", actual().linea);
            NodoAST valorOpcion = parsearExpresion();
            opcion.agregarHijo(valorOpcion); // hijo 0 de opcion: valor
            esperar("DOS_PUNTOS");

            NodoAST bloqueOpcion = new NodoAST("BLOQUE", "opcion", actual().linea);
            while (!actual().tipo.equals("OPCION")
                    && !actual().tipo.equals("POR_OMISION")
                    && !actual().tipo.equals("FIN_EVALUACION")
                    && !actual().tipo.equals("EOF")) {
                NodoAST sent = parsearSentencia();
                if (sent != null) {
                    bloqueOpcion.agregarHijo(sent);
                } else {
                    break;
                }
            }
            opcion.agregarHijo(bloqueOpcion); // hijo 1 de opcion: bloque
            nodo.agregarHijo(opcion);
        }

        if (actual().tipo.equals("POR_OMISION")) {
            consumir();
            esperar("DOS_PUNTOS");
            NodoAST porOmision = new NodoAST("POR_OMISION", "", actual().linea);
            NodoAST bloqueDef = new NodoAST("BLOQUE", "por_omision", actual().linea);
            while (!actual().tipo.equals("FIN_EVALUACION")
                    && !actual().tipo.equals("EOF")) {
                NodoAST sent = parsearSentencia();
                if (sent != null) {
                    bloqueDef.agregarHijo(sent);
                } else {
                    break;
                }
            }
            porOmision.agregarHijo(bloqueDef);
            nodo.agregarHijo(porOmision);
        }

        esperar("FIN_EVALUACION");
        return nodo;
    }

    // ── Expresiones lógicas ─────────────────────────────────────────
    // <expr_logica> ::= <expr_rel> { ("y" | "o") <expr_rel> }
    private NodoAST parsearExprLogica() {
        // Verificar negación
        if (actual().tipo.equals("OP_NO")) {
            Token tokNo = consumir();
            NodoAST nodo = new NodoAST("NEGACION", "no", tokNo.linea);
            NodoAST operando = parsearExprLogica();
            nodo.agregarHijo(operando);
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
    // <expr_rel> ::= <expresion> <op_rel> <expresion>
    private NodoAST parsearExprRelacional() {
        NodoAST izq = parsearExpresion();

        String tipo = actual().tipo;
        if (tipo.equals("OP_MAYOR") || tipo.equals("OP_MENOR")
                || tipo.equals("OP_MAYOR_IGUAL") || tipo.equals("OP_MENOR_IGUAL")
                || tipo.equals("OP_IGUAL") || tipo.equals("OP_DIFERENTE")) {
            Token tokOp = consumir();
            NodoAST der = parsearExpresion();
            NodoAST nodo = new NodoAST("EXPR_REL", tokOp.lexema, tokOp.linea);
            nodo.agregarHijo(izq);
            nodo.agregarHijo(der);
            return nodo;
        }

        return izq;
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

        if (t.tipo.equals("NUM_ENTERO")) {
            consumir();
            return new NodoAST("NUMERO", t.lexema, t.linea);
        }
        if (t.tipo.equals("NUM_DECIMAL")) {
            consumir();
            return new NodoAST("DECIMAL_LIT", t.lexema, t.linea);
        }
        if (t.tipo.equals("CADENA_LIT")) {
            consumir();
            return new NodoAST("CADENA", t.lexema, t.linea);
        }
        if (t.tipo.equals("ID")) {
            consumir();
            return new NodoAST("IDENTIFICADOR", t.lexema, t.linea);
        }
        if (t.tipo.equals("PAREN_IZQ")) {
            consumir();
            NodoAST expr = parsearExpresion();
            esperar("PAREN_DER");
            return expr;
        }

        errores.add(new ErrorCompilador("SINTÁCTICO",
            "Factor no valido: '" + t.lexema + "'", t.linea));
        consumir();
        return new NodoAST("ERROR", t.lexema, t.linea);
    }
}

// =====================================================================
//  ANALIZADOR SEMÁNTICO
//  - Verifica declaración de variables antes de uso
//  - Verifica compatibilidad de tipos
//  - Verifica constantes no se reasignen
//  - Usa tabla de símbolos con pila de ámbitos
// =====================================================================
class AnalizadorSemantico {

    private List<ErrorCompilador> errores;
    private Map<String, Simbolo> tablaSimbolos;
    private int siguienteDireccion;

    public AnalizadorSemantico() {
        errores = new ArrayList<ErrorCompilador>();
        tablaSimbolos = new HashMap<String, Simbolo>();
        siguienteDireccion = 0;
    }

    public List<ErrorCompilador> getErrores() {
        return errores;
    }

    public Map<String, Simbolo> getTablaSimbolos() {
        return tablaSimbolos;
    }

    // ── Punto de entrada ────────────────────────────────────────────
    public void analizar(NodoAST nodo) {
        if (nodo == null) return;

        if (nodo.tipo.equals("PROGRAMA")) {
            int i = 0;
            while (i < nodo.hijos.size()) {
                analizar(nodo.hijos.get(i));
                i++;
            }
            return;
        }

        if (nodo.tipo.equals("DECLARACION")) {
            analizarDeclaracion(nodo);
            return;
        }

        if (nodo.tipo.equals("ASIGNACION")) {
            analizarAsignacion(nodo);
            return;
        }

        if (nodo.tipo.equals("MOSTRAR")) {
            analizarExpresion(nodo.hijos.get(0));
            return;
        }

        if (nodo.tipo.equals("LEER")) {
            String nombreVar = nodo.hijos.get(0).valor;
            if (!tablaSimbolos.containsKey(nombreVar)) {
                errores.add(new ErrorCompilador("SEMÁNTICO",
                    "Variable '" + nombreVar + "' no declarada", nodo.linea));
            } else {
                Simbolo s = tablaSimbolos.get(nombreVar);
                if (s.esConstante) {
                    errores.add(new ErrorCompilador("SEMÁNTICO",
                        "No se puede leer sobre la constante '" + nombreVar + "'", nodo.linea));
                }
                s.inicializado = true;
            }
            return;
        }

        if (nodo.tipo.equals("VERIFICACION")) {
            analizarVerificacion(nodo);
            return;
        }

        if (nodo.tipo.equals("MIENTRAS")) {
            analizarExprLogica(nodo.hijos.get(0));
            analizarBloque(nodo.hijos.get(1));
            return;
        }

        if (nodo.tipo.equals("RECORRER")) {
            // hijo 0: variable, hijo 1: inicio, hijo 2: fin, hijo 3: bloque
            String nombreVar = nodo.hijos.get(0).valor;
            if (!tablaSimbolos.containsKey(nombreVar)) {
                errores.add(new ErrorCompilador("SEMÁNTICO",
                    "Variable '" + nombreVar + "' no declarada", nodo.linea));
            } else {
                Simbolo s = tablaSimbolos.get(nombreVar);
                if (!s.tipoDato.equals("Entero")) {
                    errores.add(new ErrorCompilador("SEMÁNTICO",
                        "Variable de Recorrer debe ser Entero, pero '" + nombreVar + "' es " + s.tipoDato,
                        nodo.linea));
                }
            }
            analizarExpresion(nodo.hijos.get(1));
            analizarExpresion(nodo.hijos.get(2));
            analizarBloque(nodo.hijos.get(3));
            return;
        }

        if (nodo.tipo.equals("EJECUTAR_HASTA")) {
            analizarBloque(nodo.hijos.get(0));
            analizarExprLogica(nodo.hijos.get(1));
            return;
        }

        if (nodo.tipo.equals("EVALUAR")) {
            String nombreVar = nodo.hijos.get(0).valor;
            if (!tablaSimbolos.containsKey(nombreVar)) {
                errores.add(new ErrorCompilador("SEMÁNTICO",
                    "Variable '" + nombreVar + "' no declarada", nodo.linea));
            }
            int i = 1;
            while (i < nodo.hijos.size()) {
                NodoAST hijo = nodo.hijos.get(i);
                if (hijo.tipo.equals("OPCION")) {
                    analizarExpresion(hijo.hijos.get(0));
                    analizarBloque(hijo.hijos.get(1));
                }
                if (hijo.tipo.equals("POR_OMISION")) {
                    analizarBloque(hijo.hijos.get(0));
                }
                i++;
            }
            return;
        }

        // Para bloques genéricos
        if (nodo.tipo.equals("BLOQUE")) {
            analizarBloque(nodo);
            return;
        }
    }

    private void analizarBloque(NodoAST bloque) {
        int i = 0;
        while (i < bloque.hijos.size()) {
            analizar(bloque.hijos.get(i));
            i++;
        }
    }

    // ── Declaración ─────────────────────────────────────────────────
    private void analizarDeclaracion(NodoAST nodo) {
        String nombreVar = nodo.hijos.get(0).valor;
        String tipoDato = nodo.valor;

        if (tablaSimbolos.containsKey(nombreVar)) {
            errores.add(new ErrorCompilador("SEMÁNTICO",
                "Variable '" + nombreVar + "' ya declarada previamente (linea "
                + tablaSimbolos.get(nombreVar).lineaDeclaracion + ")",
                nodo.linea));
            return;
        }

        Simbolo s = new Simbolo(nombreVar, tipoDato, nodo.esConstante, nodo.linea, siguienteDireccion);
        siguienteDireccion++;
        tablaSimbolos.put(nombreVar, s);

        // Si tiene inicialización (hijo 1)
        if (nodo.hijos.size() > 1) {
            String tipoExpr = analizarExpresion(nodo.hijos.get(1));
            verificarCompatibilidad(tipoDato, tipoExpr, nodo.linea);
            s.inicializado = true;
            nodo.hijos.get(0).tipoDato = tipoDato;
        }
    }

    // ── Asignación ──────────────────────────────────────────────────
    private void analizarAsignacion(NodoAST nodo) {
        String nombreVar = nodo.hijos.get(0).valor;

        if (!tablaSimbolos.containsKey(nombreVar)) {
            errores.add(new ErrorCompilador("SEMÁNTICO",
                "Variable '" + nombreVar + "' no declarada", nodo.linea));
            return;
        }

        Simbolo s = tablaSimbolos.get(nombreVar);

        if (s.esConstante) {
            errores.add(new ErrorCompilador("SEMÁNTICO",
                "No se puede modificar la constante '" + nombreVar + "'", nodo.linea));
            return;
        }

        String tipoExpr = analizarExpresion(nodo.hijos.get(1));
        verificarCompatibilidad(s.tipoDato, tipoExpr, nodo.linea);
        s.inicializado = true;
    }

    // ── Verificar compatibilidad de tipos ───────────────────────────
    private void verificarCompatibilidad(String tipoEsperado, String tipoReal, int linea) {
        if (tipoEsperado == null || tipoReal == null) return;
        if (tipoEsperado.equals(tipoReal)) return;

        // Entero puede recibir Entero
        // Decimal puede recibir Entero (promoción)
        if (tipoEsperado.equals("Decimal") && tipoReal.equals("Entero")) return;

        errores.add(new ErrorCompilador("SEMÁNTICO",
            "Tipo incompatible: se esperaba " + tipoEsperado + " pero se obtuvo " + tipoReal,
            linea));
    }

    private void analizarVerificacion(NodoAST nodo) {
        analizarExprLogica(nodo.hijos.get(0)); // condición
        analizarBloque(nodo.hijos.get(1)); // bloque verdadero
        if (nodo.hijos.size() > 2) {
            analizarBloque(nodo.hijos.get(2)); // bloque falso
        }
    }

    private void analizarExprLogica(NodoAST nodo) {
        if (nodo.tipo.equals("NEGACION")) {
            analizarExprLogica(nodo.hijos.get(0));
            return;
        }
        if (nodo.tipo.equals("EXPR_LOG")) {
            analizarExprLogica(nodo.hijos.get(0));
            analizarExprLogica(nodo.hijos.get(1));
            return;
        }
        if (nodo.tipo.equals("EXPR_REL")) {
            String tipoIzq = analizarExpresion(nodo.hijos.get(0));
            String tipoDer = analizarExpresion(nodo.hijos.get(1));
            if (tipoIzq != null && tipoDer != null) {
                if (tipoIzq.equals("Cadena") || tipoDer.equals("Cadena")) {
                    errores.add(new ErrorCompilador("SEMÁNTICO",
                        "No se pueden comparar cadenas con operadores relacionales",
                        nodo.linea));
                }
            }
            return;
        }
        // Si es una expresión simple como una variable como condición
        analizarExpresion(nodo);
    }

    // ── Analizar expresión (retorna tipo inferido) ──────────────────
    // Propagación bottom-up de tipos
    private String analizarExpresion(NodoAST nodo) {
        if (nodo == null) return null;

        if (nodo.tipo.equals("NUMERO")) {
            nodo.tipoDato = "Entero";
            return "Entero";
        }
        if (nodo.tipo.equals("DECIMAL_LIT")) {
            nodo.tipoDato = "Decimal";
            return "Decimal";
        }
        if (nodo.tipo.equals("CADENA")) {
            nodo.tipoDato = "Cadena";
            return "Cadena";
        }
        if (nodo.tipo.equals("IDENTIFICADOR")) {
            if (!tablaSimbolos.containsKey(nodo.valor)) {
                errores.add(new ErrorCompilador("SEMÁNTICO",
                    "Variable '" + nodo.valor + "' no declarada", nodo.linea));
                return null;
            }
            Simbolo s = tablaSimbolos.get(nodo.valor);
            nodo.tipoDato = s.tipoDato;
            return s.tipoDato;
        }
        if (nodo.tipo.equals("EXPR_BIN")) {
            String tipoIzq = analizarExpresion(nodo.hijos.get(0));
            String tipoDer = analizarExpresion(nodo.hijos.get(1));

            if (tipoIzq == null || tipoDer == null) return null;

            // Cadena + Cadena = concatenación, Cadena + otro = concatenación
            if (nodo.valor.equals("+")) {
                if (tipoIzq.equals("Cadena") || tipoDer.equals("Cadena")) {
                    nodo.tipoDato = "Cadena";
                    return "Cadena";
                }
            }

            // Verificar que no se usen cadenas con -, *, /
            if (!nodo.valor.equals("+")) {
                if (tipoIzq.equals("Cadena") || tipoDer.equals("Cadena")) {
                    errores.add(new ErrorCompilador("SEMÁNTICO",
                        "Operacion '" + nodo.valor + "' no valida con cadenas", nodo.linea));
                    return null;
                }
            }

            // Si alguno es Decimal, resultado es Decimal
            if (tipoIzq.equals("Decimal") || tipoDer.equals("Decimal")) {
                nodo.tipoDato = "Decimal";
                return "Decimal";
            }

            nodo.tipoDato = "Entero";
            return "Entero";
        }

        // Para nodos de error u otros
        return null;
    }
}

// =====================================================================
//  GENERADOR DE CÓDIGO INTERMEDIO Y CÓDIGO OBJETO
//  - Código intermedio: Cuádruplas (operador, arg1, arg2, resultado)
//  - Código objeto: Código de Tres Direcciones (C3D)
//    Usa: variable = op1 [op] op2, IF cond GOTO L, GOTO L,
//         PARAM t, CALL println, etiquetas L1: L2: etc.
// =====================================================================
class GeneradorCodigo {

    private List<Cuadrupla> cuadruplas;
    private List<String> codigoObjeto;
    private int contadorTemp;
    private int contadorEtiqueta;
    private Map<String, Simbolo> tablaSimbolos;

    public GeneradorCodigo(Map<String, Simbolo> tablaSimbolos) {
        this.cuadruplas = new ArrayList<Cuadrupla>();
        this.codigoObjeto = new ArrayList<String>();
        this.contadorTemp = 1;
        this.contadorEtiqueta = 1;
        this.tablaSimbolos = tablaSimbolos;
    }

    public List<Cuadrupla> getCuadruplas() {
        return cuadruplas;
    }

    public List<String> getCodigoObjeto() {
        return codigoObjeto;
    }

    private String nuevaTemp() {
        String t = "t" + contadorTemp;
        contadorTemp++;
        return t;
    }

    private String nuevaEtiqueta() {
        String e = "L" + contadorEtiqueta;
        contadorEtiqueta++;
        return e;
    }

    private void emitirCuadrupla(String op, String a1, String a2, String res) {
        cuadruplas.add(new Cuadrupla(cuadruplas.size() + 1, op, a1, a2, res));
    }

    private void emitirObjeto(String instruccion) {
        codigoObjeto.add(instruccion);
    }

    // ── Generar código a partir del AST ─────────────────────────────
    public void generar(NodoAST nodo) {
        if (nodo == null) return;

        if (nodo.tipo.equals("PROGRAMA")) {
            int i = 0;
            while (i < nodo.hijos.size()) {
                generar(nodo.hijos.get(i));
                i++;
            }
            return;
        }

        if (nodo.tipo.equals("DECLARACION")) {
            generarDeclaracion(nodo);
            return;
        }

        if (nodo.tipo.equals("ASIGNACION")) {
            generarAsignacion(nodo);
            return;
        }

        if (nodo.tipo.equals("MOSTRAR")) {
            generarMostrar(nodo);
            return;
        }

        if (nodo.tipo.equals("LEER")) {
            generarLeer(nodo);
            return;
        }

        if (nodo.tipo.equals("VERIFICACION")) {
            generarVerificacion(nodo);
            return;
        }

        if (nodo.tipo.equals("MIENTRAS")) {
            generarMientras(nodo);
            return;
        }

        if (nodo.tipo.equals("RECORRER")) {
            generarRecorrer(nodo);
            return;
        }

        if (nodo.tipo.equals("EJECUTAR_HASTA")) {
            generarEjecutarHasta(nodo);
            return;
        }

        if (nodo.tipo.equals("EVALUAR")) {
            generarEvaluar(nodo);
            return;
        }
    }

    private void generarDeclaracion(NodoAST nodo) {
        String nombre = nodo.hijos.get(0).valor;
        emitirCuadrupla("DECL", nodo.valor, "", nombre);
        // C3D: declarar con valor por defecto
        if (nodo.valor.equals("Entero")) {
            emitirObjeto(nombre + " = 0");
        } else if (nodo.valor.equals("Decimal")) {
            emitirObjeto(nombre + " = 0.0");
        } else {
            emitirObjeto(nombre + " = \"\"");
        }

        if (nodo.hijos.size() > 1) {
            String temp = generarExpresion(nodo.hijos.get(1));
            emitirCuadrupla("=", temp, "", nombre);
            emitirObjeto(nombre + " = " + temp);
        }
    }

    private void generarAsignacion(NodoAST nodo) {
        String nombre = nodo.hijos.get(0).valor;
        String temp = generarExpresion(nodo.hijos.get(1));
        emitirCuadrupla("=", temp, "", nombre);
        emitirObjeto(nombre + " = " + temp);
    }

    private void generarMostrar(NodoAST nodo) {
        String temp = generarExpresion(nodo.hijos.get(0));
        emitirCuadrupla("PRINT", temp, "", "");
        // C3D: PARAM + CALL println
        emitirObjeto("PARAM " + temp);
        emitirObjeto("CALL println");
    }

    private void generarLeer(NodoAST nodo) {
        String nombre = nodo.hijos.get(0).valor;
        emitirCuadrupla("READ", "", "", nombre);
        // C3D: CALL leer + asignar resultado
        emitirObjeto("CALL leer");
        emitirObjeto(nombre + " = retorno");
    }

    // ── IF-ELSE (segun plantilla C3D) ───────────────────────────────
    // IF [cond] GOTO L1
    // GOTO L2
    // L1: [cuerpo if]
    // GOTO L3
    // L2: [cuerpo else]
    // L3:
    private void generarVerificacion(NodoAST nodo) {
        String etqTrue = nuevaEtiqueta();
        String etqFalse = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        String condTemp = generarCondicion(nodo.hijos.get(0));

        // IF cond GOTO L_true
        emitirCuadrupla("IF_TRUE", condTemp, "", etqTrue);
        emitirObjeto("IF " + condTemp + " GOTO " + etqTrue);

        // GOTO L_false
        emitirCuadrupla("GOTO", "", "", etqFalse);
        emitirObjeto("GOTO " + etqFalse);

        // L_true: bloque verdadero
        emitirCuadrupla("LABEL", "", "", etqTrue);
        emitirObjeto(etqTrue + ":");
        generarBloque(nodo.hijos.get(1));

        if (nodo.hijos.size() > 2) {
            // GOTO L_fin (saltar el else)
            emitirCuadrupla("GOTO", "", "", etqFin);
            emitirObjeto("GOTO " + etqFin);
        }

        // L_false:
        emitirCuadrupla("LABEL", "", "", etqFalse);
        emitirObjeto(etqFalse + ":");

        // Bloque falso (else)
        if (nodo.hijos.size() > 2) {
            generarBloque(nodo.hijos.get(2));
            // L_fin:
            emitirCuadrupla("LABEL", "", "", etqFin);
            emitirObjeto(etqFin + ":");
        }
    }

    // ── WHILE (segun plantilla C3D) ─────────────────────────────────
    // L1:
    // IF [cond NO se cumple] GOTO L2
    // [cuerpo]
    // GOTO L1
    // L2:
    private void generarMientras(NodoAST nodo) {
        String etqInicio = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        // L_inicio:
        emitirCuadrupla("LABEL", "", "", etqInicio);
        emitirObjeto(etqInicio + ":");

        String condTemp = generarCondicion(nodo.hijos.get(0));

        // IF cond NO se cumple GOTO L_fin
        emitirCuadrupla("IF_FALSE", condTemp, "", etqFin);
        emitirObjeto("IF " + condTemp + " == 0 GOTO " + etqFin);

        // [cuerpo]
        generarBloque(nodo.hijos.get(1));

        // GOTO L_inicio
        emitirCuadrupla("GOTO", "", "", etqInicio);
        emitirObjeto("GOTO " + etqInicio);

        // L_fin:
        emitirCuadrupla("LABEL", "", "", etqFin);
        emitirObjeto(etqFin + ":");
    }

    // ── FOR (segun plantilla C3D) ───────────────────────────────────
    // i = 1
    // L1:
    // IF i > limite GOTO L2
    // [cuerpo]
    // i = i + 1
    // GOTO L1
    // L2:
    private void generarRecorrer(NodoAST nodo) {
        String variable = nodo.hijos.get(0).valor;
        String inicio = generarExpresion(nodo.hijos.get(1));
        String fin = generarExpresion(nodo.hijos.get(2));

        // i = inicio
        emitirCuadrupla("=", inicio, "", variable);
        emitirObjeto(variable + " = " + inicio);

        String etqInicio = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        // L_inicio:
        emitirCuadrupla("LABEL", "", "", etqInicio);
        emitirObjeto(etqInicio + ":");

        // IF i > limite GOTO L_fin
        String condTemp = nuevaTemp();
        emitirCuadrupla(">", variable, fin, condTemp);
        emitirObjeto(condTemp + " = " + variable + " > " + fin);

        emitirCuadrupla("IF_TRUE", condTemp, "", etqFin);
        emitirObjeto("IF " + condTemp + " GOTO " + etqFin);

        // [cuerpo]
        generarBloque(nodo.hijos.get(3));

        // i = i + 1
        String incTemp = nuevaTemp();
        emitirCuadrupla("+", variable, "1", incTemp);
        emitirObjeto(incTemp + " = " + variable + " + 1");
        emitirCuadrupla("=", incTemp, "", variable);
        emitirObjeto(variable + " = " + incTemp);

        // GOTO L_inicio
        emitirCuadrupla("GOTO", "", "", etqInicio);
        emitirObjeto("GOTO " + etqInicio);

        // L_fin:
        emitirCuadrupla("LABEL", "", "", etqFin);
        emitirObjeto(etqFin + ":");
    }

    // ── DO-WHILE (segun plantilla C3D) ──────────────────────────────
    // L1:
    // [cuerpo]
    // IF [cond SE cumple] GOTO L1
    private void generarEjecutarHasta(NodoAST nodo) {
        String etqInicio = nuevaEtiqueta();

        // L_inicio:
        emitirCuadrupla("LABEL", "", "", etqInicio);
        emitirObjeto(etqInicio + ":");

        // [cuerpo]
        generarBloque(nodo.hijos.get(0));

        // condicion de salida: HastaQue cond => si NO se cumple, repetir
        String condTemp = generarCondicion(nodo.hijos.get(1));
        emitirCuadrupla("IF_FALSE", condTemp, "", etqInicio);
        emitirObjeto("IF " + condTemp + " == 0 GOTO " + etqInicio);
    }

    // ── SWITCH (Evaluar) ────────────────────────────────────────────
    private void generarEvaluar(NodoAST nodo) {
        String variable = nodo.hijos.get(0).valor;
        String etqFin = nuevaEtiqueta();
        List<String> etiquetasOpciones = new ArrayList<String>();

        // Generar comparaciones para cada opción
        int i = 1;
        while (i < nodo.hijos.size()) {
            NodoAST hijo = nodo.hijos.get(i);
            if (hijo.tipo.equals("OPCION")) {
                String etqOpcion = nuevaEtiqueta();
                etiquetasOpciones.add(etqOpcion);
                String valorTemp = generarExpresion(hijo.hijos.get(0));
                String cmpTemp = nuevaTemp();
                emitirCuadrupla("==", variable, valorTemp, cmpTemp);
                emitirObjeto(cmpTemp + " = " + variable + " == " + valorTemp);
                emitirCuadrupla("IF_TRUE", cmpTemp, "", etqOpcion);
                emitirObjeto("IF " + cmpTemp + " GOTO " + etqOpcion);
            }
            i++;
        }

        // Buscar PorOmision
        String etqDefecto = null;
        i = 1;
        while (i < nodo.hijos.size()) {
            if (nodo.hijos.get(i).tipo.equals("POR_OMISION")) {
                etqDefecto = nuevaEtiqueta();
                emitirCuadrupla("GOTO", "", "", etqDefecto);
                emitirObjeto("GOTO " + etqDefecto);
            }
            i++;
        }

        if (etqDefecto == null) {
            emitirCuadrupla("GOTO", "", "", etqFin);
            emitirObjeto("GOTO " + etqFin);
        }

        // Generar bloques de opciones
        int idxEtq = 0;
        i = 1;
        while (i < nodo.hijos.size()) {
            NodoAST hijo = nodo.hijos.get(i);
            if (hijo.tipo.equals("OPCION")) {
                String etq = etiquetasOpciones.get(idxEtq);
                emitirCuadrupla("LABEL", "", "", etq);
                emitirObjeto(etq + ":");
                generarBloque(hijo.hijos.get(1));
                emitirCuadrupla("GOTO", "", "", etqFin);
                emitirObjeto("GOTO " + etqFin);
                idxEtq++;
            }
            if (hijo.tipo.equals("POR_OMISION")) {
                emitirCuadrupla("LABEL", "", "", etqDefecto);
                emitirObjeto(etqDefecto + ":");
                generarBloque(hijo.hijos.get(0));
            }
            i++;
        }

        emitirCuadrupla("LABEL", "", "", etqFin);
        emitirObjeto(etqFin + ":");
    }

    private void generarBloque(NodoAST bloque) {
        int i = 0;
        while (i < bloque.hijos.size()) {
            generar(bloque.hijos.get(i));
            i++;
        }
    }

    // ── Generar expresiones aritméticas (C3D) ───────────────────────
    // C3D: t1 = a + b  (una operacion por linea)
    private String generarExpresion(NodoAST nodo) {
        if (nodo.tipo.equals("NUMERO") || nodo.tipo.equals("DECIMAL_LIT")) {
            return nodo.valor;
        }
        if (nodo.tipo.equals("CADENA")) {
            return "\"" + nodo.valor + "\"";
        }
        if (nodo.tipo.equals("IDENTIFICADOR")) {
            return nodo.valor;
        }
        if (nodo.tipo.equals("EXPR_BIN")) {
            String izq = generarExpresion(nodo.hijos.get(0));
            String der = generarExpresion(nodo.hijos.get(1));
            String temp = nuevaTemp();

            emitirCuadrupla(nodo.valor, izq, der, temp);
            // C3D: t1 = a + b
            emitirObjeto(temp + " = " + izq + " " + nodo.valor + " " + der);
            return temp;
        }
        return nodo.valor;
    }

    // ── Generar condiciones (C3D) ───────────────────────────────────
    // C3D: t1 = a > b
    private String generarCondicion(NodoAST nodo) {
        if (nodo.tipo.equals("EXPR_REL")) {
            String izq = generarExpresion(nodo.hijos.get(0));
            String der = generarExpresion(nodo.hijos.get(1));
            String temp = nuevaTemp();
            emitirCuadrupla(nodo.valor, izq, der, temp);
            // C3D: t1 = a > b
            emitirObjeto(temp + " = " + izq + " " + nodo.valor + " " + der);
            return temp;
        }
        if (nodo.tipo.equals("EXPR_LOG")) {
            String izq = generarCondicion(nodo.hijos.get(0));
            String der = generarCondicion(nodo.hijos.get(1));
            String temp = nuevaTemp();
            if (nodo.valor.equals("y")) {
                emitirCuadrupla("AND", izq, der, temp);
                emitirObjeto(temp + " = " + izq + " AND " + der);
            } else {
                emitirCuadrupla("OR", izq, der, temp);
                emitirObjeto(temp + " = " + izq + " OR " + der);
            }
            return temp;
        }
        if (nodo.tipo.equals("NEGACION")) {
            String operando = generarCondicion(nodo.hijos.get(0));
            String temp = nuevaTemp();
            emitirCuadrupla("NOT", operando, "", temp);
            emitirObjeto(temp + " = NOT " + operando);
            return temp;
        }
        return generarExpresion(nodo);
    }
}

// =====================================================================
//  EJECUTOR DE CUÁDRUPLAS - Máquina Virtual
//  Ejecuta directamente las cuádruplas generadas (código intermedio)
//  como código objeto ejecutable.
//  Soporta: DECL, =, +, -, *, /, PRINT, READ, comparaciones,
//           AND, OR, NOT, IF_FALSE, IF_TRUE, GOTO, LABEL
// =====================================================================
class EjecutorCuadruplas {

    private Map<String, Object> memoria;
    private List<String> salidaConsola;
    private Map<String, Integer> mapaEtiquetas;
    private Scanner scanner;

    public EjecutorCuadruplas() {
        memoria = new HashMap<String, Object>();
        salidaConsola = new ArrayList<String>();
        mapaEtiquetas = new HashMap<String, Integer>();
        scanner = new Scanner(System.in);
    }

    public List<String> getSalidaConsola() {
        return salidaConsola;
    }

    // ── Ejecutar lista de cuádruplas ────────────────────────────────
    public void ejecutar(List<Cuadrupla> cuadruplas) {
        // Primer paso: construir mapa de etiquetas (LABEL -> indice)
        int idx = 0;
        while (idx < cuadruplas.size()) {
            Cuadrupla c = cuadruplas.get(idx);
            if (c.operador.equals("LABEL")) {
                mapaEtiquetas.put(c.resultado, Integer.valueOf(idx));
            }
            idx++;
        }

        // Segundo paso: ejecutar instrucción por instrucción
        int pc = 0; // program counter
        int maxInstrucciones = 100000; // proteccion contra ciclos infinitos
        int contadorInstr = 0;

        while (pc < cuadruplas.size() && contadorInstr < maxInstrucciones) {
            Cuadrupla c = cuadruplas.get(pc);
            contadorInstr++;

            // ── DECL: declarar variable ──
            if (c.operador.equals("DECL")) {
                if (!memoria.containsKey(c.resultado)) {
                    if (c.arg1.equals("Entero")) {
                        memoria.put(c.resultado, Integer.valueOf(0));
                    } else if (c.arg1.equals("Decimal")) {
                        memoria.put(c.resultado, Double.valueOf(0.0));
                    } else {
                        memoria.put(c.resultado, "");
                    }
                }
                pc++;
                continue;
            }

            // ── = : asignación ──
            if (c.operador.equals("=")) {
                Object valor = resolverValor(c.arg1);
                memoria.put(c.resultado, valor);
                pc++;
                continue;
            }

            // ── Operaciones aritméticas ──
            if (c.operador.equals("+") || c.operador.equals("-")
                    || c.operador.equals("*") || c.operador.equals("/")) {
                Object izq = resolverValor(c.arg1);
                Object der = resolverValor(c.arg2);

                // Concatenación de cadenas con +
                if (c.operador.equals("+")) {
                    if (izq instanceof String || der instanceof String) {
                        memoria.put(c.resultado, String.valueOf(izq) + String.valueOf(der));
                        pc++;
                        continue;
                    }
                }

                double valIzq = convertirADouble(izq);
                double valDer = convertirADouble(der);
                double res = 0;

                if (c.operador.equals("+")) res = valIzq + valDer;
                else if (c.operador.equals("-")) res = valIzq - valDer;
                else if (c.operador.equals("*")) res = valIzq * valDer;
                else if (c.operador.equals("/")) {
                    if (valDer == 0) {
                        System.out.println("  [ERROR EN EJECUCION] Division entre cero en cuadrupla " + c.id);
                        memoria.put(c.resultado, Integer.valueOf(0));
                        pc++;
                        continue;
                    }
                    res = valIzq / valDer;
                }

                if (izq instanceof Integer && der instanceof Integer && !c.operador.equals("/")) {
                    memoria.put(c.resultado, Integer.valueOf((int) res));
                } else {
                    memoria.put(c.resultado, Double.valueOf(res));
                }
                pc++;
                continue;
            }

            // ── PRINT ──
            if (c.operador.equals("PRINT")) {
                Object valor = resolverValor(c.arg1);
                String salida = String.valueOf(valor);
                salidaConsola.add(salida);
                System.out.println("  >> " + salida);
                pc++;
                continue;
            }

            // ── READ: leer desde teclado ──
            if (c.operador.equals("READ")) {
                String nombre = c.resultado;
                System.out.print("  << Ingrese valor para '" + nombre + "': ");
                String entrada = scanner.nextLine().trim();

                // Intentar como entero
                try {
                    int valorInt = Integer.parseInt(entrada);
                    memoria.put(nombre, Integer.valueOf(valorInt));
                    pc++;
                    continue;
                } catch (NumberFormatException e1) {
                    // No es entero
                }

                // Intentar como decimal
                try {
                    double valorDec = Double.parseDouble(entrada);
                    memoria.put(nombre, Double.valueOf(valorDec));
                    pc++;
                    continue;
                } catch (NumberFormatException e2) {
                    // No es decimal
                }

                // Es cadena
                memoria.put(nombre, entrada);
                pc++;
                continue;
            }

            // ── Comparaciones: >, <, >=, <=, ==, != ──
            if (c.operador.equals(">") || c.operador.equals("<")
                    || c.operador.equals(">=") || c.operador.equals("<=")
                    || c.operador.equals("==") || c.operador.equals("!=")) {
                Object izq = resolverValor(c.arg1);
                Object der = resolverValor(c.arg2);
                double valIzq = convertirADouble(izq);
                double valDer = convertirADouble(der);
                boolean resultado = false;

                if (c.operador.equals(">"))  resultado = valIzq > valDer;
                if (c.operador.equals("<"))  resultado = valIzq < valDer;
                if (c.operador.equals(">=")) resultado = valIzq >= valDer;
                if (c.operador.equals("<=")) resultado = valIzq <= valDer;
                if (c.operador.equals("==")) resultado = valIzq == valDer;
                if (c.operador.equals("!=")) resultado = valIzq != valDer;

                memoria.put(c.resultado, Boolean.valueOf(resultado));
                pc++;
                continue;
            }

            // ── AND, OR, NOT ──
            if (c.operador.equals("AND")) {
                boolean izq = resolverBooleano(c.arg1);
                boolean der = resolverBooleano(c.arg2);
                memoria.put(c.resultado, Boolean.valueOf(izq && der));
                pc++;
                continue;
            }
            if (c.operador.equals("OR")) {
                boolean izq = resolverBooleano(c.arg1);
                boolean der = resolverBooleano(c.arg2);
                memoria.put(c.resultado, Boolean.valueOf(izq || der));
                pc++;
                continue;
            }
            if (c.operador.equals("NOT")) {
                boolean val = resolverBooleano(c.arg1);
                memoria.put(c.resultado, Boolean.valueOf(!val));
                pc++;
                continue;
            }

            // ── IF_FALSE: salto condicional si falso ──
            if (c.operador.equals("IF_FALSE")) {
                boolean cond = resolverBooleano(c.arg1);
                if (!cond) {
                    if (mapaEtiquetas.containsKey(c.resultado)) {
                        pc = mapaEtiquetas.get(c.resultado).intValue();
                        continue;
                    }
                }
                pc++;
                continue;
            }

            // ── IF_TRUE: salto condicional si verdadero ──
            if (c.operador.equals("IF_TRUE")) {
                boolean cond = resolverBooleano(c.arg1);
                if (cond) {
                    if (mapaEtiquetas.containsKey(c.resultado)) {
                        pc = mapaEtiquetas.get(c.resultado).intValue();
                        continue;
                    }
                }
                pc++;
                continue;
            }

            // ── GOTO: salto incondicional ──
            if (c.operador.equals("GOTO")) {
                if (mapaEtiquetas.containsKey(c.resultado)) {
                    pc = mapaEtiquetas.get(c.resultado).intValue();
                    continue;
                }
                pc++;
                continue;
            }

            // ── LABEL: no-op (ya mapeadas) ──
            if (c.operador.equals("LABEL")) {
                pc++;
                continue;
            }

            // Instrucción no reconocida, saltar
            pc++;
        }

        if (contadorInstr >= maxInstrucciones) {
            System.out.println("  [ADVERTENCIA] Ejecucion detenida: posible ciclo infinito");
        }
    }

    // ── Resolver un valor (puede ser literal, cadena o variable/temporal) ──
    private Object resolverValor(String arg) {
        if (arg == null || arg.isEmpty()) return Integer.valueOf(0);

        // Cadena literal entre comillas
        if (arg.startsWith("\"") && arg.endsWith("\"")) {
            return arg.substring(1, arg.length() - 1);
        }

        // Intentar como entero
        try {
            return Integer.valueOf(Integer.parseInt(arg));
        } catch (NumberFormatException e1) {
            // No es entero
        }

        // Intentar como decimal
        try {
            return Double.valueOf(Double.parseDouble(arg));
        } catch (NumberFormatException e2) {
            // No es decimal
        }

        // Buscar en memoria (variable o temporal)
        if (memoria.containsKey(arg)) {
            return memoria.get(arg);
        }

        return Integer.valueOf(0);
    }

    private boolean resolverBooleano(String arg) {
        if (memoria.containsKey(arg)) {
            Object val = memoria.get(arg);
            if (val instanceof Boolean) return ((Boolean) val).booleanValue();
            if (val instanceof Integer) return ((Integer) val).intValue() != 0;
            if (val instanceof Double) return ((Double) val).doubleValue() != 0.0;
        }
        return false;
    }

    private double convertirADouble(Object obj) {
        if (obj instanceof Integer) return ((Integer) obj).doubleValue();
        if (obj instanceof Double) return ((Double) obj).doubleValue();
        return 0.0;
    }
}

// =====================================================================
//  CLASE PRINCIPAL - Orquesta todas las fases del compilador
// =====================================================================
public class proyectofinal {

    // ── Impresión del AST en consola (tipo diagrama) ────────────────
    private static void imprimirAST(NodoAST nodo, String prefijo, boolean esUltimo) {
        if (nodo == null) return;

        String etiqueta = nodo.tipo;
        if (nodo.valor != null && !nodo.valor.isEmpty()) {
            etiqueta = etiqueta + " [" + nodo.valor + "]";
        }
        if (nodo.tipoDato != null) {
            etiqueta = etiqueta + " : " + nodo.tipoDato;
        }

        System.out.println(prefijo + (esUltimo ? "└── " : "├── ") + etiqueta);

        String nuevoPrefijo = prefijo + (esUltimo ? "    " : "│   ");
        int i = 0;
        while (i < nodo.hijos.size()) {
            boolean ultimo = (i == nodo.hijos.size() - 1);
            imprimirAST(nodo.hijos.get(i), nuevoPrefijo, ultimo);
            i++;
        }
    }

    // ── Método principal ────────────────────────────────────────────
    public static void main(String[] args) {

        // ============================================================
        //  PASO 0: Leer archivo fuente
        // ============================================================
        String nombreArchivo = "programa.pj";

        // Si se pasa un argumento por línea de comandos, usar ese archivo
        if (args.length > 0) {
            nombreArchivo = args[0];
        }

        String codigoFuente = "";
        try {
            BufferedReader br = new BufferedReader(new FileReader(nombreArchivo));
            StringBuilder sb = new StringBuilder();
            String lineaTexto = br.readLine();
            while (lineaTexto != null) {
                sb.append(lineaTexto);
                sb.append("\n");
                lineaTexto = br.readLine();
            }
            br.close();
            codigoFuente = sb.toString();
        } catch (FileNotFoundException e) {
            System.out.println("ERROR: No se encontro el archivo '" + nombreArchivo + "'");
            System.out.println("Asegurate de crear el archivo con el codigo fuente.");
            System.out.println("Ejemplo de uso: java proyectofinal programa.pj");
            return;
        } catch (IOException e) {
            System.out.println("ERROR: No se pudo leer el archivo '" + nombreArchivo + "'");
            return;
        }

        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("COMPILADOR PSEUDOJAVA", 70) + "║");
        System.out.println("║" + centrar("Lenguaje en Español - Compiladores e Interpretes", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        System.out.println();
        System.out.println(repChar('─', 72));
        System.out.println("  CODIGO FUENTE (" + nombreArchivo + "):");
        System.out.println(repChar('─', 72));

        // Imprimir código fuente con números de línea
        String[] lineasCodigo = codigoFuente.split("\n");
        int numLinea = 1;
        while (numLinea <= lineasCodigo.length) {
            System.out.printf("  %3d | %s%n", numLinea, lineasCodigo[numLinea - 1]);
            numLinea++;
        }
        System.out.println(repChar('─', 72));

        List<ErrorCompilador> todosLosErrores = new ArrayList<ErrorCompilador>();

        // ============================================================
        //  FASE 1: ANÁLISIS LÉXICO
        // ============================================================
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("FASE 1: ANALISIS LEXICO", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        Lexer lexer = new Lexer();
        List<Token> tokens = lexer.escanear(codigoFuente);

        // Imprimir tokens
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  TOKENS ENCONTRADOS");
        System.out.println("  " + repChar('=', 68));
        System.out.printf("  | %-4s | %-22s | %-25s | %-5s |%n", "#", "TIPO", "LEXEMA", "LINEA");
        System.out.println("  " + repChar('-', 68));

        int numToken = 1;
        int idx = 0;
        while (idx < tokens.size()) {
            Token t = tokens.get(idx);
            if (!t.tipo.equals("EOF")) {
                String lexemaMostrar = t.lexema;
                if (lexemaMostrar.length() > 25) {
                    lexemaMostrar = lexemaMostrar.substring(0, 22) + "...";
                }
                System.out.printf("  | %-4d | %-22s | %-25s | %-5d |%n",
                    numToken, t.tipo, lexemaMostrar, t.linea);
                numToken++;
            }
            idx++;
        }
        System.out.println("  " + repChar('=', 68));
        System.out.println("  Total de tokens: " + (numToken - 1));

        // Errores léxicos
        int i = 0;
        while (i < lexer.getErrores().size()) {
            todosLosErrores.add(lexer.getErrores().get(i));
            i++;
        }

        if (lexer.getErrores().size() > 0) {
            System.out.println();
            System.out.println("  *** ERRORES LEXICOS: " + lexer.getErrores().size() + " ***");
            i = 0;
            while (i < lexer.getErrores().size()) {
                System.out.println("  " + lexer.getErrores().get(i));
                i++;
            }
        } else {
            System.out.println("  Sin errores lexicos.");
        }

        // ============================================================
        //  FASE 2: ANÁLISIS SINTÁCTICO
        // ============================================================
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("FASE 2: ANALISIS SINTACTICO", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        Parser parser = new Parser(tokens);
        NodoAST ast = parser.parsearPrograma();

        // Errores sintácticos
        i = 0;
        while (i < parser.getErrores().size()) {
            todosLosErrores.add(parser.getErrores().get(i));
            i++;
        }

        // Imprimir AST
        System.out.println();
        System.out.println("  ARBOL SINTACTICO ABSTRACTO (AST):");
        System.out.println("  " + repChar('-', 50));
        imprimirAST(ast, "  ", true);

        if (parser.getErrores().size() > 0) {
            System.out.println();
            System.out.println("  *** ERRORES SINTACTICOS: " + parser.getErrores().size() + " ***");
            i = 0;
            while (i < parser.getErrores().size()) {
                System.out.println("  " + parser.getErrores().get(i));
                i++;
            }
        } else {
            System.out.println();
            System.out.println("  Sin errores sintacticos.");
        }

        // ============================================================
        //  FASE 3: ANÁLISIS SEMÁNTICO
        // ============================================================
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("FASE 3: ANALISIS SEMANTICO", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        AnalizadorSemantico semantico = new AnalizadorSemantico();
        semantico.analizar(ast);

        // Tabla de símbolos
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  TABLA DE SIMBOLOS");
        System.out.println("  " + repChar('=', 68));
        System.out.printf("  | %-15s | %-10s | %-10s | %-8s | %-8s |%n",
            "NOMBRE", "TIPO", "CONSTANTE", "INIC.", "DIR.");
        System.out.println("  " + repChar('-', 68));

        Map<String, Simbolo> tabla = semantico.getTablaSimbolos();
        for (Map.Entry<String, Simbolo> entrada : tabla.entrySet()) {
            Simbolo s = entrada.getValue();
            System.out.printf("  | %-15s | %-10s | %-10s | %-8s | %-8d |%n",
                s.nombre, s.tipoDato,
                (s.esConstante ? "Si" : "No"),
                (s.inicializado ? "Si" : "No"),
                s.direccion);
        }
        System.out.println("  " + repChar('=', 68));
        System.out.println("  Total de simbolos: " + tabla.size());

        // Errores semánticos
        i = 0;
        while (i < semantico.getErrores().size()) {
            todosLosErrores.add(semantico.getErrores().get(i));
            i++;
        }

        if (semantico.getErrores().size() > 0) {
            System.out.println();
            System.out.println("  *** ERRORES SEMANTICOS: " + semantico.getErrores().size() + " ***");
            i = 0;
            while (i < semantico.getErrores().size()) {
                System.out.println("  " + semantico.getErrores().get(i));
                i++;
            }
        } else {
            System.out.println();
            System.out.println("  Sin errores semanticos.");
        }

        // ============================================================
        //  FASE 4: GENERACIÓN DE CÓDIGO INTERMEDIO Y CÓDIGO OBJETO
        // ============================================================
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("FASE 4: CODIGO INTERMEDIO Y CODIGO OBJETO", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        GeneradorCodigo generador = new GeneradorCodigo(tabla);

        // Solo generar código si no hay errores
        if (todosLosErrores.size() == 0) {
            generador.generar(ast);

            // Imprimir cuádruplas
            System.out.println();
            System.out.println("  " + repChar('=', 68));
            System.out.println("  CODIGO INTERMEDIO (CUADRUPLAS)");
            System.out.println("  " + repChar('=', 68));
            System.out.printf("  | %-4s | %-12s | %-14s | %-14s | %-12s |%n",
                "#", "OPERADOR", "ARG1", "ARG2", "RESULTADO");
            System.out.println("  " + repChar('-', 68));

            List<Cuadrupla> cuadruplas = generador.getCuadruplas();
            i = 0;
            while (i < cuadruplas.size()) {
                Cuadrupla c = cuadruplas.get(i);
                System.out.printf("  | %-4d | %-12s | %-14s | %-14s | %-12s |%n",
                    c.id, c.operador, c.arg1, c.arg2, c.resultado);
                i++;
            }
            System.out.println("  " + repChar('=', 68));
            System.out.println("  Total de cuadruplas: " + cuadruplas.size());

            // Imprimir código objeto (C3D)
            System.out.println();
            System.out.println("  " + repChar('=', 68));
            System.out.println("  CODIGO OBJETO - CODIGO DE TRES DIRECCIONES (C3D)");
            System.out.println("  " + repChar('=', 68));

            List<String> codigoObj = generador.getCodigoObjeto();
            int numInstr = 1;
            i = 0;
            while (i < codigoObj.size()) {
                System.out.printf("  %4d: %s%n", numInstr, codigoObj.get(i));
                numInstr++;
                i++;
            }
            System.out.println("  " + repChar('=', 68));

        } else {
            System.out.println();
            System.out.println("  No se genero codigo debido a errores previos.");
        }

        // ============================================================
        //  FASE 5: EJECUCIÓN DEL CÓDIGO OBJETO
        //  Se ejecutan las cuádruplas generadas en la Fase 4
        // ============================================================
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("FASE 5: EJECUCION DEL CODIGO OBJETO", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        if (todosLosErrores.size() == 0) {
            System.out.println();
            System.out.println("  Ejecutando las cuadruplas generadas...");
            System.out.println("  Salida del programa:");
            System.out.println("  " + repChar('-', 40));

            EjecutorCuadruplas ejecutor = new EjecutorCuadruplas();
            ejecutor.ejecutar(generador.getCuadruplas());

            System.out.println("  " + repChar('-', 40));
            System.out.println("  Codigo objeto ejecutado correctamente.");
        } else {
            System.out.println();
            System.out.println("  No se ejecuto el programa debido a errores.");
        }

        // ============================================================
        //  RESUMEN DE ERRORES
        // ============================================================
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("RESUMEN DE ERRORES", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        if (todosLosErrores.size() == 0) {
            System.out.println();
            System.out.println("  ✓ Compilacion exitosa. 0 errores encontrados.");
        } else {
            System.out.println();
            System.out.println("  Total de errores: " + todosLosErrores.size());
            System.out.println("  " + repChar('-', 60));
            i = 0;
            while (i < todosLosErrores.size()) {
                System.out.println("  " + (i + 1) + ". " + todosLosErrores.get(i));
                i++;
            }
        }

        System.out.println();
        System.out.println(repChar('═', 72));
        System.out.println("  Compilacion finalizada.");
        System.out.println(repChar('═', 72));
    }

    // ── Utilidades de formato ───────────────────────────────────────
    private static String repChar(char c, int n) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < n) {
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    private static String centrar(String texto, int ancho) {
        int espacios = ancho - texto.length();
        int izq = espacios / 2;
        int der = espacios - izq;
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < izq) { sb.append(' '); i++; }
        sb.append(texto);
        i = 0;
        while (i < der) { sb.append(' '); i++; }
        return sb.toString();
    }
}

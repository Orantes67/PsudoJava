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
import java.util.List;
import java.util.Map;

// =====================================================================
//  CLASE PRINCIPAL - Orquesta todas las fases del compilador
// =====================================================================
public class Main {

    // ── Método principal ────────────────────────────────────────────
    public static void main(String[] args) {

        // PASO 0: Leer archivo fuente
        String nombreArchivo = "programa.pj";
        if (args.length > 0) {
            nombreArchivo = args[0];
        }

        String codigoFuente = leerArchivo(nombreArchivo);
        if (codigoFuente == null) return;

        imprimirEncabezado("COMPILADOR PSEUDOJAVA",
            "Lenguaje en Español - Compiladores e Interpretes");

        imprimirCodigoFuente(codigoFuente, nombreArchivo);

        List<ErrorCompilador> todosLosErrores = new ArrayList<>();

        // FASE 1: ANÁLISIS LÉXICO
        imprimirTituloFase("FASE 1: ANALISIS LEXICO");

        Lexer lexer = new Lexer();
        List<Token> tokens = lexer.escanear(codigoFuente);

        imprimirTokens(tokens);
        todosLosErrores.addAll(lexer.getErrores());
        imprimirErroresFase("LEXICOS", lexer.getErrores());

        // FASE 2: ANÁLISIS SINTÁCTICO
        imprimirTituloFase("FASE 2: ANALISIS SINTACTICO");

        Parser parser = new Parser(tokens);
        NodoAST ast = parser.parsearPrograma();

        todosLosErrores.addAll(parser.getErrores());

        System.out.println();
        System.out.println("  ARBOL SINTACTICO ABSTRACTO (AST):");
        System.out.println("  " + repChar('-', 50));
        imprimirAST(ast, "  ", true);

        imprimirErroresFase("SINTACTICOS", parser.getErrores());

        // FASE 3: ANÁLISIS SEMÁNTICO
        imprimirTituloFase("FASE 3: ANALISIS SEMANTICO");

        AnalizadorSemantico semantico = new AnalizadorSemantico();
        semantico.analizar(ast);

        Map<String, Simbolo> tabla = semantico.getTablaSimbolos();
        imprimirTablaSimbolos(tabla);

        todosLosErrores.addAll(semantico.getErrores());
        imprimirErroresFase("SEMANTICOS", semantico.getErrores());

        // FASE 4: GENERACIÓN DE CÓDIGO INTERMEDIO
        imprimirTituloFase("FASE 4: GENERACION DE CODIGO INTERMEDIO");

        GeneradorCodigo generador = new GeneradorCodigo(tabla);
        List<Cuadrupla> cuadruplasOptimizadas = null;
        List<String> codigoObjetoFinal = null;

        if (todosLosErrores.isEmpty()) {
            generador.generar(ast);
            imprimirCuadruplas(generador.getCuadruplas(), "CODIGO INTERMEDIO ORIGINAL (CUADRUPLAS)");

            // FASE 5: OPTIMIZACIÓN DE CÓDIGO INTERMEDIO
            imprimirTituloFase("FASE 5: OPTIMIZACION DE CODIGO INTERMEDIO");

            OptimizadorCodigo optimizador = new OptimizadorCodigo();
            cuadruplasOptimizadas = optimizador.optimizar(generador.getCuadruplas());

            imprimirReporteOptimizaciones(optimizador);
            imprimirCuadruplas(cuadruplasOptimizadas, "CODIGO INTERMEDIO OPTIMIZADO (CUADRUPLAS)");
            imprimirComparacion(generador.getCuadruplas().size(),
                                cuadruplasOptimizadas.size(),
                                optimizador.getTotalOptimizaciones());

            codigoObjetoFinal = optimizador.getCodigoObjetoOptimizado();

            // FASE 6: GENERACIÓN DE CÓDIGO OBJETO
            imprimirTituloFase("FASE 6: GENERACION DE CODIGO OBJETO");
            imprimirCodigoObjeto(codigoObjetoFinal);

            // Guardar código objeto en archivo .obj
            String archivoObj = nombreArchivo.replaceAll("\\.[^.]+$", "") + ".obj";
            guardarCodigoObjeto(codigoObjetoFinal, archivoObj);
        } else {
            System.out.println();
            System.out.println("  No se genero codigo debido a errores previos.");
        }

        // FASE 7: EJECUCIÓN DEL CÓDIGO OBJETO
        imprimirTituloFase("FASE 7: EJECUCION DEL CODIGO OBJETO");

        if (todosLosErrores.isEmpty()) {
            System.out.println();
            System.out.println("  Ejecutando las cuadruplas optimizadas...");
            System.out.println("  Salida del programa:");
            System.out.println("  " + repChar('-', 40));

            EjecutorCuadruplas ejecutor = new EjecutorCuadruplas();
            ejecutor.ejecutar(cuadruplasOptimizadas);

            System.out.println("  " + repChar('-', 40));
            System.out.println("  Codigo objeto ejecutado correctamente.");
        } else {
            System.out.println();
            System.out.println("  No se ejecuto el programa debido a errores.");
        }

        // RESUMEN DE ERRORES
        imprimirResumenErrores(todosLosErrores);

        System.out.println();
        System.out.println(repChar('═', 72));
        System.out.println("  Compilacion finalizada.");
        System.out.println(repChar('═', 72));
    }

    // ── Lectura de archivo fuente ───────────────────────────────────
    private static String leerArchivo(String nombreArchivo) {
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
            return sb.toString();
        } catch (FileNotFoundException e) {
            System.out.println("ERROR: No se encontro el archivo '" + nombreArchivo + "'");
            System.out.println("Asegurate de crear el archivo con el codigo fuente.");
            System.out.println("Ejemplo de uso: java proyectofinal programa.pj");
            return null;
        } catch (IOException e) {
            System.out.println("ERROR: No se pudo leer el archivo '" + nombreArchivo + "'");
            return null;
        }
    }

    // ── Impresión del AST en consola ────────────────────────────────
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
        for (int i = 0; i < nodo.hijos.size(); i++) {
            boolean ultimo = (i == nodo.hijos.size() - 1);
            imprimirAST(nodo.hijos.get(i), nuevoPrefijo, ultimo);
        }
    }

    // ── Impresión de tokens ─────────────────────────────────────────
    private static void imprimirTokens(List<Token> tokens) {
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  TOKENS ENCONTRADOS");
        System.out.println("  " + repChar('=', 68));
        System.out.printf("  | %-4s | %-22s | %-25s | %-5s |%n", "#", "TIPO", "LEXEMA", "LINEA");
        System.out.println("  " + repChar('-', 68));

        int numToken = 1;
        for (Token t : tokens) {
            if (!t.tipo.equals("EOF")) {
                String lexemaMostrar = t.lexema;
                if (lexemaMostrar.length() > 25) {
                    lexemaMostrar = lexemaMostrar.substring(0, 22) + "...";
                }
                System.out.printf("  | %-4d | %-22s | %-25s | %-5d |%n",
                    numToken, t.tipo, lexemaMostrar, t.linea);
                numToken++;
            }
        }
        System.out.println("  " + repChar('=', 68));
        System.out.println("  Total de tokens: " + (numToken - 1));
    }

    // ── Impresión de tabla de símbolos ───────────────────────────────
    private static void imprimirTablaSimbolos(Map<String, Simbolo> tabla) {
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  TABLA DE SIMBOLOS");
        System.out.println("  " + repChar('=', 68));
        System.out.printf("  | %-15s | %-10s | %-10s | %-8s | %-8s |%n",
            "NOMBRE", "TIPO", "CONSTANTE", "INIC.", "DIR.");
        System.out.println("  " + repChar('-', 68));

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
    }

    // ── Impresión de cuádruplas ─────────────────────────────────────
    private static void imprimirCuadruplas(List<Cuadrupla> cuadruplas, String titulo) {
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  " + titulo);
        System.out.println("  " + repChar('=', 68));
        System.out.printf("  | %-4s | %-12s | %-14s | %-14s | %-12s |%n",
            "#", "OPERADOR", "ARG1", "ARG2", "RESULTADO");
        System.out.println("  " + repChar('-', 68));

        for (Cuadrupla c : cuadruplas) {
            System.out.printf("  | %-4d | %-12s | %-14s | %-14s | %-12s |%n",
                c.id, c.operador, c.arg1, c.arg2, c.resultado);
        }
        System.out.println("  " + repChar('=', 68));
        System.out.println("  Total de cuadruplas: " + cuadruplas.size());
    }

    // ── Impresión del reporte de optimizaciones ─────────────────────
    private static void imprimirReporteOptimizaciones(OptimizadorCodigo opt) {
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  REPORTE DE OPTIMIZACIONES APLICADAS");
        System.out.println("  " + repChar('=', 68));

        List<String> reporte = opt.getReporte();
        if (reporte.isEmpty()) {
            System.out.println("  No se aplicaron optimizaciones (codigo ya optimo).");
        } else {
            int n = 1;
            for (String linea : reporte) {
                System.out.printf("  %3d. %s%n", n, linea);
                n++;
            }
        }
        System.out.println("  " + repChar('-', 68));
        System.out.println("  Total de optimizaciones: " + opt.getTotalOptimizaciones());
    }

    // ── Comparación antes/después ──────────────────────────────────
    private static void imprimirComparacion(int original, int optimizado, int totalOpts) {
        int reduccion = original - optimizado;
        double porcentaje = original > 0 ? (reduccion * 100.0 / original) : 0.0;
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  COMPARACION: ANTES vs DESPUES DE OPTIMIZAR");
        System.out.println("  " + repChar('=', 68));
        System.out.printf("  Cuadruplas originales   : %d%n", original);
        System.out.printf("  Cuadruplas optimizadas  : %d%n", optimizado);
        System.out.printf("  Reduccion               : %d cuadruplas (%.1f%%)%n", reduccion, porcentaje);
        System.out.printf("  Optimizaciones aplicadas: %d%n", totalOpts);
        System.out.println("  " + repChar('=', 68));
    }

    // ── Impresión de código objeto (C3D) ────────────────────────────
    private static void imprimirCodigoObjeto(List<String> codigoObj) {
        System.out.println();
        System.out.println("  " + repChar('=', 68));
        System.out.println("  CODIGO OBJETO - CODIGO DE TRES DIRECCIONES (C3D)");
        System.out.println("  " + repChar('=', 68));

        int numInstr = 1;
        for (String instruccion : codigoObj) {
            System.out.printf("  %4d: %s%n", numInstr, instruccion);
            numInstr++;
        }
        System.out.println("  " + repChar('=', 68));
    }

    // ── Guardar código objeto en archivo .obj ─────────────────────────
    private static void guardarCodigoObjeto(List<String> codigoObj, String nombreArchivo) {
        try {
            PrintWriter pw = new PrintWriter(new FileWriter(nombreArchivo));
            int numInstr = 1;
            for (String instruccion : codigoObj) {
                pw.printf("%4d: %s%n", numInstr, instruccion);
                numInstr++;
            }
            pw.close();
            System.out.println();
            System.out.println("  Codigo objeto guardado en: " + nombreArchivo);
        } catch (IOException e) {
            System.out.println("  ERROR: No se pudo guardar el archivo '" + nombreArchivo + "'");
        }
    }

    // ── Impresión de código fuente ──────────────────────────────────
    private static void imprimirCodigoFuente(String codigoFuente, String nombreArchivo) {
        System.out.println();
        System.out.println(repChar('─', 72));
        System.out.println("  CODIGO FUENTE (" + nombreArchivo + "):");
        System.out.println(repChar('─', 72));

        String[] lineasCodigo = codigoFuente.split("\n");
        for (int numLinea = 1; numLinea <= lineasCodigo.length; numLinea++) {
            System.out.printf("  %3d | %s%n", numLinea, lineasCodigo[numLinea - 1]);
        }
        System.out.println(repChar('─', 72));
    }

    // ── Impresión de errores por fase ───────────────────────────────
    private static void imprimirErroresFase(String nombreFase, List<ErrorCompilador> errores) {
        if (!errores.isEmpty()) {
            System.out.println();
            System.out.println("  *** ERRORES " + nombreFase + ": " + errores.size() + " ***");
            for (ErrorCompilador error : errores) {
                System.out.println("  " + error);
            }
        } else {
            System.out.println();
            System.out.println("  Sin errores " + nombreFase.toLowerCase() + ".");
        }
    }

    // ── Resumen de errores ──────────────────────────────────────────
    private static void imprimirResumenErrores(List<ErrorCompilador> todosLosErrores) {
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar("RESUMEN DE ERRORES", 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");

        if (todosLosErrores.isEmpty()) {
            System.out.println();
            System.out.println("  ✓ Compilacion exitosa. 0 errores encontrados.");
        } else {
            System.out.println();
            System.out.println("  Total de errores: " + todosLosErrores.size());
            System.out.println("  " + repChar('-', 60));
            for (int i = 0; i < todosLosErrores.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + todosLosErrores.get(i));
            }
        }
    }

    // ── Encabezado y títulos ────────────────────────────────────────
    private static void imprimirEncabezado(String titulo, String subtitulo) {
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar(titulo, 70) + "║");
        System.out.println("║" + centrar(subtitulo, 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");
    }

    private static void imprimirTituloFase(String titulo) {
        System.out.println();
        System.out.println("╔" + repChar('═', 70) + "╗");
        System.out.println("║" + centrar(titulo, 70) + "║");
        System.out.println("╚" + repChar('═', 70) + "╝");
    }

    // ── Utilidades de formato ───────────────────────────────────────
    private static String repChar(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    private static String centrar(String texto, int ancho) {
        int espacios = ancho - texto.length();
        int izq = espacios / 2;
        int der = espacios - izq;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < izq; i++) { sb.append(' '); }
        sb.append(texto);
        for (int i = 0; i < der; i++) { sb.append(' '); }
        return sb.toString();
    }
}

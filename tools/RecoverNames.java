import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.tools.*;


public final class RecoverNames {
    record Decl(String name, String type, long line, long start, Tree tree, String kind) {}
    record Scope(Map<String, List<Decl>> declarations) {}
    static String q(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\"";
    }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        List<Path> paths;
        try (var files = Files.walk(root)) {
            paths = files.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var manager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(null, manager, diagnostics,
                    List.of("-proc:none", "--release", "25"), null, manager.getJavaFileObjectsFromPaths(paths));
            var positions = Trees.instance(task).getSourcePositions();
            List<String> matches = new ArrayList<>();
            List<String> unresolved = new ArrayList<>();
            for (CompilationUnitTree unit : task.parse()) {
                Path path = Path.of(unit.getSourceFile().toUri());
                String relative = root.relativize(path).toString().replace('\\', '/');
                Set<String> allDeclarations = new HashSet<>();
                new TreeScanner<Void, Void>() {
                    @Override public Void visitVariable(VariableTree n, Void v) { allDeclarations.add(n.getName().toString()); return super.visitVariable(n,v); }
                    @Override public Void visitMethod(MethodTree n, Void v) { allDeclarations.add(n.getName().toString()); return super.visitMethod(n,v); }
                    @Override public Void visitClass(ClassTree n, Void v) { allDeclarations.add(n.getSimpleName().toString()); return super.visitClass(n,v); }
                }.scan(unit,null);
                new TreePathScanner<Void, Void>() {
                    final Deque<Scope> scopes = new ArrayDeque<>();
                    void push() { scopes.push(new Scope(new HashMap<>())); }
                    void pop() { scopes.pop(); }
                    String location(IdentifierTree n, String name) {
                        long start = positions.getStartPosition(unit,n);
                        long end = positions.getEndPosition(unit,n);
                        return "\"source\":" + q(relative) + ",\"identifier\":" + q(name)
                                + ",\"replacement\":" + q(name.substring(0,name.length()-1))
                                + ",\"start\":" + start + ",\"end\":" + end
                                + ",\"line\":" + unit.getLineMap().getLineNumber(start);
                    }
                    @Override public Void visitClass(ClassTree n, Void v) { push(); var out=super.visitClass(n,v); pop(); return out; }
                    @Override public Void visitMethod(MethodTree n, Void v) { push(); var out=super.visitMethod(n,v); pop(); return out; }
                    @Override public Void visitLambdaExpression(LambdaExpressionTree n, Void v) { push(); var out=super.visitLambdaExpression(n,v); pop(); return out; }
                    @Override public Void visitBlock(BlockTree n, Void v) { push(); var out=super.visitBlock(n,v); pop(); return out; }
                    @Override public Void visitForLoop(ForLoopTree n, Void v) { push(); var out=super.visitForLoop(n,v); pop(); return out; }
                    @Override public Void visitEnhancedForLoop(EnhancedForLoopTree n, Void v) {
                        scan(n.getExpression(),v); push(); scan(n.getVariable(),v); scan(n.getStatement(),v); pop(); return null;
                    }
                    @Override public Void visitCatch(CatchTree n, Void v) { push(); var out=super.visitCatch(n,v); pop(); return out; }
                    @Override public Void visitSwitch(SwitchTree n, Void v) { push(); var out=super.visitSwitch(n,v); pop(); return out; }
                    @Override public Void visitSwitchExpression(SwitchExpressionTree n, Void v) { push(); var out=super.visitSwitchExpression(n,v); pop(); return out; }
                    @Override public Void visitTry(TryTree n, Void v) {
                        push(); for (var resource:n.getResources()) scan(resource,v); scan(n.getBlock(),v); pop();
                        for (var caught:n.getCatches()) scan(caught,v); scan(n.getFinallyBlock(),v); return null;
                    }
                    @Override public Void visitVariable(VariableTree n, Void v) {
                        Tree parent=getCurrentPath().getParentPath().getLeaf();
                        if (!(parent instanceof ClassTree) && !scopes.isEmpty()) {
                            long start=positions.getStartPosition(unit,n);
                            String kind=parent instanceof MethodTree ? "method-parameter"
                                    : parent instanceof LambdaExpressionTree ? "lambda-parameter"
                                    : parent instanceof CatchTree ? "catch-parameter" : "local";
                            Decl declaration=new Decl(n.getName().toString(), n.getType()==null ? "inferred" : n.getType().toString(),
                                    unit.getLineMap().getLineNumber(start),start,n,kind);
                            scopes.peek().declarations().computeIfAbsent(declaration.name(),ignored->new ArrayList<>()).add(declaration);
                        }
                        return super.visitVariable(n,v);
                    }
                    @Override public Void visitIdentifier(IdentifierTree n, Void v) {
                        String name=n.getName().toString();
                        if (name.length()<2 || !name.endsWith("x")) return null;
                        if (scopes.stream().anyMatch(scope -> scope.declarations().containsKey(name))) return null;
                        String base=name.substring(0,name.length()-1);
                        if (!allDeclarations.contains(base)) return null;
                        String info=location(n,name);
                        if (name.startsWith("class_")) {
                            unresolved.add("{"+info+",\"reason\":\"Ambiguous class variable family\"}"); return null;
                        }
                        Tree parent=getCurrentPath().getParentPath().getLeaf();
                        if (parent instanceof MethodInvocationTree invocation && invocation.getMethodSelect()==n) {
                            unresolved.add("{"+info+",\"reason\":\"Method invocation rather than variable reference\"}"); return null;
                        }
                        List<Decl> visible=null;
                        for (Scope scope:scopes) {
                            if (scope.declarations().containsKey(base)) { visible=scope.declarations().get(base); break; }
                        }
                        if (visible==null || visible.size()!=1) {
                            unresolved.add("{"+info+",\"reason\":"+q(visible==null ? "No visible parameter or local with exact base name" : "Duplicate visible declarations")+"}"); return null;
                        }
                        Decl declaration=visible.getFirst();
                        for (TreePath cursor=getCurrentPath().getParentPath(); cursor!=null; cursor=cursor.getParentPath()) {
                            if (cursor.getLeaf()==declaration.tree()) {
                                unresolved.add("{"+info+",\"reason\":\"Reference in candidate declaration initializer\"}"); return null;
                            }
                        }
                        matches.add("{"+info+",\"declaration_line\":"+declaration.line()
                                +",\"declaration_type\":"+q(declaration.type())+",\"declaration_kind\":"+q(declaration.kind())+"}");
                        return null;
                    }
                }.scan(unit,null);
            }
            long errors=diagnostics.getDiagnostics().stream().filter(d->d.getKind()==Diagnostic.Kind.ERROR).count();
            System.out.println("{\"source_units_scanned\":"+paths.size()+",\"parse_errors\":"+errors
                    +",\"matches\":["+String.join(",",matches)+"],\"unresolved\":["+String.join(",",unresolved)+"]}");
            if (errors!=0) System.exit(1);
        }
    }
}

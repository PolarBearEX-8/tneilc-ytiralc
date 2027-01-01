import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.lang.model.element.Element;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.tools.ToolProvider;

public final class NormalizeImports {
    private record Edit(Path file, long start, long end, String text) {}

    public static void main(String[] arguments) throws Exception {
        Path root = Path.of(arguments.length == 0 ? "." : arguments[0]).toAbsolutePath().normalize();
        List<Path> files;
        try (var paths = Files.walk(root.resolve("src"))) {
            files = paths.filter(path -> path.toString().endsWith(".java")).sorted().toList();
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        List<Edit> edits = new ArrayList<>();
        try (var manager = compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(null, manager, diagnostic -> {},
                    List.of("-proc:none", "-encoding", "UTF-8", "--release", "25", "-classpath",
                            Files.readString(root.resolve("build/compile-classpath.txt"))),
                    null, manager.getJavaFileObjectsFromPaths(files));
            var units = new ArrayList<CompilationUnitTree>();
            task.parse().forEach(units::add);
            task.analyze();
            Trees trees = Trees.instance(task);
            for (var unit : units) {
                Path file = Path.of(unit.getSourceFile().toUri());
                String source = Files.readString(file);
                Map<String, String> visible = new HashMap<>();
                Set<String> existingImports = new TreeSet<>();
                Set<String> additions = new TreeSet<>();
                for (var imported : unit.getImports()) {
                    if (!imported.isStatic()) {
                        String qualified = imported.getQualifiedIdentifier().toString();
                        existingImports.add(qualified);
                        visible.put(qualified.substring(qualified.lastIndexOf('.') + 1), qualified);
                    }
                }
                new TreeScanner<Void, Void>() {
                    @Override
                    public Void visitClass(ClassTree declaration, Void unused) {
                        String simple = declaration.getSimpleName().toString();
                        visible.putIfAbsent(simple, unit.getPackageName() + "." + simple);
                        return super.visitClass(declaration, unused);
                    }
                }.scan(unit, null);
                new TreePathScanner<Void, Void>() {
                    @Override
                    public Void visitImport(ImportTree imported, Void unused) {
                        return null;
                    }

                    @Override
                    public Void visitMemberSelect(MemberSelectTree selected, Void unused) {
                        Element element = trees.getElement(getCurrentPath());
                        if (element instanceof TypeElement type
                                && selected.toString().equals(type.getQualifiedName().toString())) {
                            TypeElement outer = type;
                            while (outer.getEnclosingElement() instanceof TypeElement enclosing) {
                                outer = enclosing;
                            }
                            String qualified = outer.getQualifiedName().toString();
                            String simple = outer.getSimpleName().toString();
                            String current = visible.get(simple);
                            if (current == null || current.equals(qualified)) {
                                visible.put(simple, qualified);
                                String packageName = ((PackageElement) outer.getEnclosingElement())
                                        .getQualifiedName().toString();
                                if (!packageName.equals("java.lang")
                                        && !packageName.equals(unit.getPackageName().toString())
                                        && !existingImports.contains(qualified)) {
                                    additions.add(qualified);
                                }
                                long start = trees.getSourcePositions().getStartPosition(unit, selected);
                                long end = trees.getSourcePositions().getEndPosition(unit, selected);
                                if (start >= 0 && end > start) {
                                    String shortened = simple + type.getQualifiedName().toString()
                                            .substring(qualified.length());
                                    edits.add(new Edit(file, start, end, shortened));
                                    return null;
                                }
                            }
                        }
                        return super.visitMemberSelect(selected, unused);
                    }
                }.scan(unit, null);
                if (!additions.isEmpty()) {
                    int start = source.indexOf(';') + 1;
                    if (!unit.getImports().isEmpty()) {
                        start = (int) trees.getSourcePositions().getStartPosition(unit, unit.getImports().getFirst());
                    }
                    StringBuilder imports = new StringBuilder();
                    if (unit.getImports().isEmpty()) {
                        imports.append("\n\n");
                    }
                    for (String addition : additions) {
                        imports.append("import ").append(addition).append(";\n");
                    }
                    edits.add(new Edit(file, start, start + 1, imports + source.substring(start, start + 1)));
                }
            }
        }
        StringBuilder json = new StringBuilder("[\n");
        for (var edit : edits) {
            if (json.length() > 2) {
                json.append(",\n");
            }
            json.append("{\"file\":").append(quote(edit.file().toString()))
                    .append(",\"start\":").append(edit.start())
                    .append(",\"end\":").append(edit.end())
                    .append(",\"text\":").append(quote(edit.text())).append('}');
        }
        json.append("\n]\n");
        Files.writeString(root.resolve("logs/import-edits.json"), json);
        System.out.println("Type references normalized: " + edits.size());
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }
}

import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;

public final class RecoverTypes {
    static Trees trees;
    static Types types;
    static Elements elements;
    static final Map<Element, Ref> declarations = new HashMap<>();
    static final IdentityHashMap<Tree, Ref> expressions = new IdentityHashMap<>();
    static final IdentityHashMap<Tree, TreePath> paths = new IdentityHashMap<>();
    static final List<Insertion> insertions = new ArrayList<>();
    static final Set<String> containers = Set.of(
            "java.lang.Iterable", "java.util.Collection", "java.util.List",
            "java.util.ArrayList", "java.util.LinkedList", "java.util.Set",
            "java.util.HashSet", "java.util.LinkedHashSet", "java.util.TreeSet",
            "java.util.Map", "java.util.HashMap", "java.util.LinkedHashMap",
            "java.util.IdentityHashMap", "java.util.WeakHashMap", "java.util.TreeMap",
            "java.util.concurrent.ConcurrentHashMap", "java.util.concurrent.ConcurrentMap",
            "java.util.concurrent.CopyOnWriteArrayList",
            "java.util.concurrent.CopyOnWriteArraySet",
            "java.util.concurrent.ConcurrentLinkedQueue", "java.util.Queue",
            "java.util.Deque", "java.util.ArrayDeque", "java.util.Optional",
            "java.util.Map.Entry", "java.util.Comparator",
            "java.util.function.Consumer", "java.util.function.Predicate",
            "java.util.function.Function", "java.util.function.ToIntFunction",
            "java.util.function.Supplier", "java.util.stream.Stream", "java.util.Iterator",
            "java.util.concurrent.CompletableFuture", "java.util.function.BiConsumer",
            "java.util.function.BiFunction");

    static final class Slot {
        Slot parent = this;
        final List<Ref> values = new ArrayList<>();
        Slot root() {
            if (parent != this) parent = parent.root();
            return parent;
        }
        void join(Slot other) {
            Slot first = root();
            Slot second = other.root();
            if (first == second) return;
            second.parent = first;
            first.values.addAll(second.values);
        }
        void accept(Ref value) {
            if (value != null && !value.name.equals("java.lang.Object")) root().values.add(value);
        }
    }

    record Ref(String name, List<Slot> arguments) {}
    record Insertion(CompilationUnitTree unit, Tree type, Ref reference) {}

    static Ref reference(TypeMirror mirror) {
        if (mirror == null) return null;
        if (mirror.getKind().isPrimitive()) mirror = types.boxedClass((PrimitiveType) mirror).asType();
        if (mirror instanceof ArrayType array) {
            return new Ref(array.toString(), List.of());
        }
        if (!(mirror instanceof DeclaredType declared) || mirror.getKind() == TypeKind.ERROR) return null;
        TypeElement element = (TypeElement) declared.asElement();
        String name = element.getQualifiedName().toString();
        if (name.isBlank()) return null;
        List<Slot> arguments = new ArrayList<>();
        if (!declared.getTypeArguments().isEmpty()) {
            for (TypeMirror argument : declared.getTypeArguments()) {
                Slot slot = new Slot();
                slot.accept(reference(argument));
                arguments.add(slot);
            }
        } else if (containers.contains(name)) {
            for (TypeParameterElement ignored : element.getTypeParameters()) arguments.add(new Slot());
        }
        return new Ref(name, arguments);
    }

    static TypeMirror mirror(Tree tree) {
        TreePath path = paths.get(tree);
        return path == null ? null : trees.getTypeMirror(path);
    }

    static Element element(Tree tree) {
        TreePath path = paths.get(tree);
        return path == null ? null : trees.getElement(path);
    }

    static void unify(Ref first, Ref second) {
        if (first == null || second == null || first.arguments.size() != second.arguments.size()) return;
        for (int index = 0; index < first.arguments.size(); index++)
            first.arguments.get(index).join(second.arguments.get(index));
    }

    static Ref slotValue(Slot slot) {
        List<Ref> values = slot.root().values;
        if (values.isEmpty()) return null;
        Ref result = values.getFirst();
        for (Ref value : values) {
            if (result.name.equals(value.name)) {
                unify(result, value);
            } else {
                String common = commonName(result.name, value.name);
                result = new Ref(common, List.of());
            }
        }
        return result;
    }

    static String commonName(String first, String second) {
        if (first.equals(second)) return first;
        TypeElement firstElement = elements.getTypeElement(first);
        TypeElement secondElement = elements.getTypeElement(second);
        if (firstElement == null || secondElement == null) return "java.lang.Object";
        ArrayDeque<TypeMirror> pending = new ArrayDeque<>();
        pending.add(firstElement.asType());
        Set<String> visited = new HashSet<>();
        while (!pending.isEmpty()) {
            TypeMirror current = pending.removeFirst();
            String name = types.erasure(current).toString();
            if (!visited.add(name)) continue;
            if (types.isSubtype(types.erasure(secondElement.asType()), types.erasure(current))) return name;
            List<? extends TypeMirror> parents = types.directSupertypes(current);
            parents.stream().filter(parent -> parent instanceof DeclaredType declared
                    && declared.asElement().getKind().isClass()).forEach(pending::addLast);
            parents.stream().filter(parent -> parent instanceof DeclaredType declared
                    && declared.asElement().getKind().isInterface()).forEach(pending::addLast);
        }
        return "java.lang.Object";
    }

    static Ref argument(Ref owner, int index) {
        return owner == null || owner.arguments.size() <= index ? null : slotValue(owner.arguments.get(index));
    }

    static void accept(Ref owner, int index, Ref value) {
        if (owner != null && owner.arguments.size() > index) owner.arguments.get(index).accept(value);
    }

    static Ref collection(String name, Slot slot) {
        return new Ref(name, List.of(slot));
    }

    static boolean map(Ref value) {
        return value != null && value.arguments.size() == 2 && value.name.contains("Map")
                && !value.name.endsWith("Entry");
    }

    static Ref expression(Tree tree) {
        if (tree == null) return null;
        Element symbol = element(tree);
        if (tree instanceof IdentifierTree || tree instanceof MemberSelectTree) {
            Ref declaration = declarations.get(symbol);
            if (declaration != null) return declaration;
        }
        if (tree instanceof ParenthesizedTree parentheses) return expression(parentheses.getExpression());
        if (tree instanceof TypeCastTree cast) {
            Ref target = expression(cast.getType());
            constrain(cast.getExpression(), target);
            return target;
        }
        if (tree instanceof MethodInvocationTree invocation) {
            String name = invocation.getMethodSelect() instanceof MemberSelectTree member
                    ? member.getIdentifier().toString() : invocation.getMethodSelect().toString();
            Ref receiver = invocation.getMethodSelect() instanceof MemberSelectTree member
                    ? expression(member.getExpression()) : null;
            List<? extends ExpressionTree> arguments = invocation.getArguments();
            if (receiver != null && !receiver.arguments.isEmpty()) {
                if (map(receiver)) {
                    if (name.equals("computeIfAbsent") && !arguments.isEmpty()) {
                        accept(receiver, 0, expression(arguments.getFirst()));
                        if (arguments.size() > 1 && arguments.get(1) instanceof LambdaExpressionTree lambda
                                && lambda.getBody() instanceof ExpressionTree body) accept(receiver, 1, expression(body));
                    }
                    if (Set.of("put", "putIfAbsent", "getOrDefault").contains(name) && arguments.size() >= 2) {
                        accept(receiver, 0, expression(arguments.get(0)));
                        accept(receiver, 1, expression(arguments.get(1)));
                    }
                    if (name.equals("putAll") && arguments.size() == 1) unify(receiver, expression(arguments.getFirst()));
                    if (name.equals("keySet")) return collection("java.util.Set", receiver.arguments.get(0));
                    if (name.equals("values")) return collection("java.util.Collection", receiver.arguments.get(1));
                    if (name.equals("entrySet")) {
                        Slot slot = new Slot();
                        slot.accept(new Ref("java.util.Map.Entry", receiver.arguments));
                        return collection("java.util.Set", slot);
                    }
                    if (Set.of("get", "getOrDefault", "remove", "put", "putIfAbsent", "computeIfAbsent", "compute").contains(name))
                        return argument(receiver, 1);
                } else {
                    if (Set.of("accept", "apply", "test", "applyAsInt", "compare").contains(name)) {
                        for (int index = 0; index < arguments.size(); index++)
                            accept(receiver, name.equals("compare") ? 0 : index, expression(arguments.get(index)));
                    }
                    if (receiver.name.equals("java.util.concurrent.CompletableFuture")
                            && Set.of("complete", "completeOnTimeout").contains(name) && !arguments.isEmpty())
                        accept(receiver, 0, expression(arguments.getFirst()));
                    if (receiver.name.equals("java.util.concurrent.CompletableFuture")
                            && Set.of("completeOnTimeout", "orTimeout", "whenComplete", "exceptionally").contains(name)) return receiver;
                    if (Set.of("iterator", "descendingIterator").contains(name))
                        return collection("java.util.Iterator", receiver.arguments.getFirst());
                    if (Set.of("add", "offer", "push", "addFirst", "addLast").contains(name) && !arguments.isEmpty())
                        accept(receiver, 0, expression(arguments.getLast()));
                    if (Set.of("addAll", "retainAll").contains(name) && !arguments.isEmpty())
                        unify(receiver, expression(arguments.getLast()));
                    if (Set.of("get", "getFirst", "getLast", "peek", "pop", "poll", "orElse", "next", "join").contains(name))
                        return argument(receiver, 0);
                    if (Set.of("stream", "parallelStream").contains(name))
                        return collection("java.util.stream.Stream", receiver.arguments.getFirst());
                    if (Set.of("filter", "sorted", "distinct", "limit", "skip", "peek").contains(name)) return receiver;
                    if (name.equals("toList")) return collection("java.util.List", receiver.arguments.getFirst());
                }
                if (receiver.name.equals("java.util.function.Function") && name.equals("apply")) return argument(receiver, 1);
                if (receiver.name.equals("java.util.function.BiFunction") && name.equals("apply")) return argument(receiver, 2);
                if (receiver.name.endsWith("Map.Entry")) {
                    if (name.equals("getKey")) return argument(receiver, 0);
                    if (name.equals("getValue")) return argument(receiver, 1);
                }
            }
            Ref declaration = declarations.get(symbol);
            if (declaration != null) return declaration;
        }
        return expressions.computeIfAbsent(tree, ignored -> reference(mirror(tree)));
    }

    static void constrain(Tree tree, Ref target) {
        if (tree == null || target == null) return;
        if (tree instanceof ParenthesizedTree parentheses) {
            constrain(parentheses.getExpression(), target);
            return;
        }
        if (tree instanceof MethodInvocationTree invocation
                && invocation.getMethodSelect() instanceof MemberSelectTree member) {
            Ref receiver = expression(member.getExpression());
            String name = member.getIdentifier().toString();
            if (Set.of("get", "getFirst", "getLast", "poll", "peek", "orElse", "getOrDefault", "computeIfAbsent").contains(name))
                accept(receiver, map(receiver) ? 1 : 0, target);
            if (name.equals("getKey")) accept(receiver, 0, target);
            if (name.equals("getValue")) accept(receiver, 1, target);
            if (name.equals("apply") && receiver != null && receiver.name.equals("java.util.function.Function")) accept(receiver, 1, target);
            if (name.equals("apply") && receiver != null && receiver.name.equals("java.util.function.BiFunction")) accept(receiver, 2, target);
        }
        unify(expression(tree), target);
    }

    static String render(Ref reference, Set<Slot> active) {
        if (reference == null) return "java.lang.Object";
        if (reference.arguments.isEmpty()) return reference.name;
        List<String> arguments = new ArrayList<>();
        for (Slot slot : reference.arguments) {
            Slot root = slot.root();
            if (!active.add(root)) return reference.name;
            arguments.add(render(slotValue(root), active));
            active.remove(root);
        }
        return reference.name + "<" + String.join(", ", arguments) + ">";
    }

    static String quoted(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\"";
    }

    public static void main(String[] arguments) throws Exception {
        Path root = Path.of(arguments[0]).toAbsolutePath();
        List<Path> sources;
        try (var files = Files.walk(root.resolve("src"))) {
            sources = files.filter(file -> file.toString().endsWith(".java")).sorted().toList();
        }
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            JavacTask task = (JavacTask) compiler.getTask(null, manager, diagnostics,
                    List.of("-proc:none", "--release", "25", "-Xmaxerrs", "10000",
                            "-classpath", Files.readString(root.resolve("build/compile-classpath.txt"))),
                    null, manager.getJavaFileObjectsFromPaths(sources));
            trees = Trees.instance(task);
            types = task.getTypes();
            elements = task.getElements();
            List<CompilationUnitTree> units = new ArrayList<>();
            task.parse().forEach(units::add);
            task.analyze();
            for (CompilationUnitTree unit : units) {
                new TreePathScanner<Void, Void>() {
                    @Override public Void scan(Tree tree, Void ignored) {
                        if (tree != null) paths.put(tree, getCurrentPath() == null
                                ? new TreePath(unit) : new TreePath(getCurrentPath(), tree));
                        return super.scan(tree, ignored);
                    }
                }.scan(unit, null);
            }
            for (CompilationUnitTree unit : units) {
                new TreePathScanner<Void, Void>() {
                    void declare(Tree tree, Tree type) {
                        Element symbol = element(tree);
                        Ref reference = expression(type);
                        if (symbol != null && reference != null) {
                            declarations.put(symbol, reference);
                            if (!reference.arguments.isEmpty() && (!(type instanceof ParameterizedTypeTree)
                                    || type.toString().contains("java.lang.Object")))
                                insertions.add(new Insertion(unit, type, reference));
                        }
                    }
                    @Override public Void visitVariable(VariableTree variable, Void ignored) {
                        if (variable.getType() != null) declare(variable, variable.getType());
                        return super.visitVariable(variable, ignored);
                    }
                    @Override public Void visitMethod(MethodTree method, Void ignored) {
                        if (method.getReturnType() != null) declare(method, method.getReturnType());
                        return super.visitMethod(method, ignored);
                    }
                }.scan(unit, null);
            }
            for (int pass = 0; pass < 4; pass++) {
                for (CompilationUnitTree unit : units) {
                    new TreePathScanner<Void, Void>() {
                        Ref returnType;
                        @Override public Void visitMethod(MethodTree method, Void ignored) {
                            Ref previous = returnType;
                            returnType = declarations.get(element(method));
                            super.visitMethod(method, ignored);
                            returnType = previous;
                            return null;
                        }
                        @Override public Void visitReturn(ReturnTree returned, Void ignored) {
                            constrain(returned.getExpression(), returnType);
                            return super.visitReturn(returned, ignored);
                        }
                        @Override public Void visitVariable(VariableTree variable, Void ignored) {
                            constrain(variable.getInitializer(), declarations.get(element(variable)));
                            return super.visitVariable(variable, ignored);
                        }
                        @Override public Void visitAssignment(AssignmentTree assignment, Void ignored) {
                            constrain(assignment.getExpression(), expression(assignment.getVariable()));
                            return super.visitAssignment(assignment, ignored);
                        }
                        @Override public Void visitEnhancedForLoop(EnhancedForLoopTree loop, Void ignored) {
                            Ref collection = expression(loop.getExpression());
                            accept(collection, 0, expression(loop.getVariable().getType()));
                            return super.visitEnhancedForLoop(loop, ignored);
                        }
                        @Override public Void visitMethodInvocation(MethodInvocationTree invocation, Void ignored) {
                            expression(invocation);
                            Element symbol = element(invocation);
                            if (symbol instanceof ExecutableElement method) {
                                List<? extends VariableElement> parameters = method.getParameters();
                                for (int index = 0; index < Math.min(parameters.size(), invocation.getArguments().size()); index++) {
                                    Ref parameter = declarations.get(parameters.get(index));
                                    if (parameter != null) constrain(invocation.getArguments().get(index), parameter);
                                }
                            }
                            return super.visitMethodInvocation(invocation, ignored);
                        }
                        @Override public Void visitTypeCast(TypeCastTree cast, Void ignored) {
                            expression(cast);
                            return super.visitTypeCast(cast, ignored);
                        }
                        @Override public Void visitNewClass(NewClassTree constructor, Void ignored) {
                            Element symbol = element(constructor);
                            if (symbol instanceof ExecutableElement method) {
                                List<? extends VariableElement> parameters = method.getParameters();
                                for (int index = 0; index < Math.min(parameters.size(), constructor.getArguments().size()); index++) {
                                    Ref parameter = declarations.get(parameters.get(index));
                                    if (parameter != null) constrain(constructor.getArguments().get(index), parameter);
                                }
                            }
                            return super.visitNewClass(constructor, ignored);
                        }
                    }.scan(unit, null);
                }
            }
            List<String> edits = new ArrayList<>();
            if (arguments.length > 1 && arguments[1].equals("--polish")) {
                for (CompilationUnitTree unit : units) {
                    new TreePathScanner<Void, Void>() {
                        void edit(Tree tree, String text) {
                            long start = trees.getSourcePositions().getStartPosition(unit, tree);
                            long end = trees.getSourcePositions().getEndPosition(unit, tree);
                            if (start < 0 || end <= start) return;
                            edits.add("{\"file\":" + quoted(Path.of(unit.getSourceFile().toUri()).toString())
                                    + ",\"start\":" + start + ",\"end\":" + end + ",\"text\":" + quoted(text) + "}");
                        }
                        @Override public Void visitNewClass(NewClassTree constructor, Void ignored) {
                            TypeMirror type = mirror(constructor.getIdentifier());
                            if (type instanceof DeclaredType declared && declared.getTypeArguments().isEmpty()
                                    && declared.asElement() instanceof TypeElement element && !element.getTypeParameters().isEmpty()
                                    && constructor.getClassBody() == null && !(constructor.getIdentifier() instanceof ParameterizedTypeTree))
                                edit(constructor.getIdentifier(), constructor.getIdentifier() + "<>");
                            return super.visitNewClass(constructor, ignored);
                        }
                        @Override public Void visitEnhancedForLoop(EnhancedForLoopTree loop, Void ignored) {
                            TypeMirror type = mirror(loop.getExpression());
                            String variableType = loop.getVariable().getType().toString();
                            if (type instanceof DeclaredType declared && !declared.getTypeArguments().isEmpty()
                                    && variableType.contains("Entry")) edit(loop.getVariable().getType(), "var");
                            if (loop.getExpression() instanceof MethodInvocationTree invocation
                                    && invocation.getMethodSelect() instanceof MemberSelectTree member
                                    && member.getIdentifier().contentEquals("entrySet")
                                    && type instanceof DeclaredType declared && declared.getTypeArguments().isEmpty())
                                edit(loop.getExpression(), "(java.util.Set<java.util.Map.Entry>) " + loop.getExpression());
                            return super.visitEnhancedForLoop(loop, ignored);
                        }
                        @Override public Void visitTypeCast(TypeCastTree cast, Void ignored) {
                            TypeMirror target = mirror(cast.getType());
                            TypeMirror source = mirror(cast.getExpression());
                            if (target instanceof DeclaredType destination && source instanceof DeclaredType origin
                                    && destination.getTypeArguments().isEmpty() && !origin.getTypeArguments().isEmpty()
                                    && types.isAssignable(types.erasure(source), types.erasure(target))) {
                                long start = trees.getSourcePositions().getStartPosition(unit, cast);
                                long end = trees.getSourcePositions().getStartPosition(unit, cast.getExpression());
                                if (start >= 0 && end > start) edits.add("{\"file\":" + quoted(Path.of(unit.getSourceFile().toUri()).toString())
                                        + ",\"start\":" + start + ",\"end\":" + end + ",\"text\":\"\"}");
                            }
                            return super.visitTypeCast(cast, ignored);
                        }
                        @Override public Void visitVariable(VariableTree variable, Void ignored) {
                            Tree parent = getCurrentPath().getParentPath().getLeaf();
                            TypeMirror source = mirror(variable.getInitializer());
                            TypeMirror target = mirror(variable.getType());
                            if (parent instanceof BlockTree && source instanceof DeclaredType origin
                                    && !origin.getTypeArguments().isEmpty() && target instanceof DeclaredType destination
                                    && destination.getTypeArguments().isEmpty() && !destination.asElement().getSimpleName().contentEquals("Object"))
                                edit(variable.getType(), "var");
                            return super.visitVariable(variable, ignored);
                        }
                    }.scan(unit, null);
                }
            } else {
            for (Insertion insertion : insertions) {
                String resolved = render(insertion.reference, new HashSet<>());
                if (!resolved.contains("<") || resolved.endsWith("<java.lang.Object>")
                        || resolved.endsWith("<java.lang.Object, java.lang.Object>")) continue;
                long start = trees.getSourcePositions().getStartPosition(insertion.unit, insertion.type);
                long end = trees.getSourcePositions().getEndPosition(insertion.unit, insertion.type);
                String file = Path.of(insertion.unit.getSourceFile().toUri()).toString();
                edits.add("{\"file\":" + quoted(file) + ",\"start\":" + start + ",\"end\":" + end
                        + ",\"text\":" + quoted(resolved) + "}");
            }
            }
            Files.writeString(root.resolve("logs/type-edits.json"), "[" + String.join(",\n", edits) + "]\n");
            List<String> errors = new ArrayList<>();
            for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                if (diagnostic.getKind() != Diagnostic.Kind.ERROR) continue;
                errors.add("{\"file\":" + quoted(diagnostic.getSource() == null ? "" : diagnostic.getSource().getName())
                        + ",\"line\":" + diagnostic.getLineNumber() + ",\"column\":" + diagnostic.getColumnNumber()
                        + ",\"start\":" + diagnostic.getStartPosition() + ",\"end\":" + diagnostic.getEndPosition()
                        + ",\"code\":" + quoted(diagnostic.getCode())
                        + ",\"message\":" + quoted(diagnostic.getMessage(Locale.ROOT)) + "}");
            }
            Files.writeString(root.resolve("logs/diagnostics.json"), "[" + String.join(",\n", errors) + "]\n");
            System.out.println("Errors: " + errors.size() + "; generic declarations recovered: " + edits.size());
        }
    }
}

///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 21
//DEPS com.github.javaparser:javaparser-core:3.26.4

// Generates skills/vaadin-playwright-test/api-reference.md — a dense, complete
// signature index of every DramaFinder element wrapper — straight from source,
// so it can never drift from the released API.
//
// Run locally:   jbang tools/generate-api-reference.java
// In CI:         see .github/workflows/api-reference.yml
//
// It lives in the SKILL folder on purpose: the skill is the self-contained
// artifact that travels to consumer projects, so the reference must be inside
// it (a copy in docs/ would not ship with the skill). llms.txt links to this
// same path via a raw GitHub URL.
//
// The build also copies this file into the jar at
// META-INF/dramafinder/api-reference.md (see maven-resources-plugin in pom.xml),
// which is the only copy that reaches an agent working offline: the jar and the
// pom are the only DramaFinder files a dependency resolve puts in ~/.m2.

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ParserConfiguration.LanguageLevel;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.nodeTypes.NodeWithJavadoc;
import com.github.javaparser.javadoc.Javadoc;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

// Package-private on purpose: JBang compiles this under its hyphenated file name,
// and javac only allows a *public* top-level class to differ from the file name.
class GenerateApiReference {

    static final Path REPO = Paths.get(System.getProperty("repo.dir", "."));
    static final Path PACKAGE_DIR = REPO.resolve("src/main/java/org/vaadin/addons/dramafinder");
    static final Path ELEMENT_DIR = PACKAGE_DIR.resolve("element");
    static final Path OUT = REPO.resolve("skills/vaadin-playwright-test/api-reference.md");

    // Top-level types in the root package, in the order a test author meets them.
    // They are how you get a Page at all, so the reference is useless without
    // them — leaving them out is what sent agents to `javap -c` on the jar.
    static final List<String> SETUP_TYPES = List.of("AbstractBasePlaywrightIT", "spring/SpringPlaywrightIT",
            "spring/SpringTestLogin", "spring/TestLoginConfiguration",
            "HasTestView", "AutoWait", "RouteNavigation", "VaadinClient", "ClientSideErrors",
            "Accessibility");

    // Method keys (name/arity) declared by the shared mixins and by VaadinElement.
    // They are what tells a plain mixin implementation apart from an override
    // that redefines documented behaviour — see includeMethod(MethodDeclaration).
    static final Set<String> MIXIN_METHODS = new HashSet<>();
    static final Set<String> BASE_METHODS = new HashSet<>();

    public static void main(String[] args) throws IOException {
        StaticJavaParser.getParserConfiguration().setLanguageLevel(LanguageLevel.JAVA_21);

        // Parse every top-level type, keyed by simple name.
        Map<String, TypeDeclaration<?>> elements = new TreeMap<>(); // element wrappers (alpha)
        Map<String, TypeDeclaration<?>> mixins = new TreeMap<>();    // element/shared/*
        Map<String, TypeDeclaration<?>> queries = new TreeMap<>();   // element/query/*
        Map<String, TypeDeclaration<?>> setup = new LinkedHashMap<>(); // root package, SETUP_TYPES order
        TypeDeclaration<?> base = null;                              // VaadinElement

        for (String name : SETUP_TYPES) {
            Path f = PACKAGE_DIR.resolve(name + ".java");
            if (!Files.exists(f)) continue;
            StaticJavaParser.parse(f).getTypes().stream()
                    .filter(TypeDeclaration::isPublic)
                    .forEach(t -> setup.put(t.getNameAsString(), t));
        }

        List<Path> files;
        try (Stream<Path> s = Files.walk(ELEMENT_DIR)) {
            files = s.filter(p -> p.toString().endsWith(".java")).sorted().collect(Collectors.toList());
        }
        for (Path f : files) {
            // Skip the internal utils package — not part of the public test API.
            if (f.getParent().getFileName().toString().equals("utils")) continue;
            CompilationUnit cu = StaticJavaParser.parse(f);
            for (TypeDeclaration<?> t : cu.getTypes()) {
                if (!t.isPublic()) continue;
                String name = t.getNameAsString();
                if (t instanceof AnnotationDeclaration) continue;      // @PlaywrightElement marker
                boolean shared = f.getParent().getFileName().toString().equals("shared");
                boolean query = f.getParent().getFileName().toString().equals("query");
                if (shared) { mixins.put(name, t); }
                else if (query) { queries.put(name, t); }
                else if (name.equals("VaadinElement")) { base = t; }
                else { elements.put(name, t); }
            }
        }

        // Where each inherited method comes from, so an override can be classified.
        mixins.values().forEach(t -> t.getMethods().forEach(m -> MIXIN_METHODS.add(methodKey(m))));
        if (base != null) {
            base.getMethods().stream()
                    .filter(m -> !isOverride(m)) // VaadinElement's own mixin impls (getLocator)
                    .forEach(m -> BASE_METHODS.add(methodKey(m)));
        }

        StringBuilder md = new StringBuilder();
        String version = readVersion();

        md.append("# DramaFinder API Reference\n\n");
        md.append("> **Auto-generated from source — do not edit by hand.** ");
        md.append("Regenerate with `jbang tools/generate-api-reference.java`.\n");
        md.append("> DramaFinder ").append(version).append(" — ")
          .append(elements.size()).append(" element wrappers.\n\n");
        md.append("Complete public API of every DramaFinder element wrapper. Each element lists ");
        md.append("the shared mixin interfaces it implements; those interfaces' methods are ");
        md.append("documented once under **Shared mixins** at the end (not repeated per element) — ");
        md.append("except where an element overrides one to change its behaviour, in which case ");
        md.append("the element lists it again with the behaviour that applies there. ");
        md.append("Method one-liners come from Javadoc.\n\n");
        md.append("**Do not decompile the DramaFinder jar to discover its API — it is all here.** ");
        md.append("This same file ships *inside* the jar, so it is readable with no network:\n\n");
        md.append("```\n");
        md.append("unzip -p ~/.m2/repository/org/vaadin/addons/dramafinder/*/dramafinder-*.jar \\\n");
        md.append("  META-INF/dramafinder/api-reference.md\n");
        md.append("```\n\n");

        // How to get a Page in the first place. Without this an agent has no way
        // in, and goes decompiling AbstractBasePlaywrightIT to find out.
        renderSetup(md, setup);

        // Component tag → wrapper → factories index. Machine-derived from the
        // @PlaywrightElement annotation and each wrapper's static factory
        // methods, so it can never drift: factory methods are NOT uniform
        // across elements, and this table is the authoritative list.
        renderIndex(md, elements);

        // The typed query builder: find(page, X.class).withLabel(..).single().
        renderQueries(md, queries);

        // Table of contents for the elements.
        md.append("## Elements\n\n");
        md.append(elements.keySet().stream()
                .map(n -> "[" + n + "](#" + anchor(n) + ")")
                .collect(Collectors.joining(" · ")));
        md.append("\n\n");

        for (var e : elements.entrySet()) {
            renderType(md, e.getValue(), 3, true);
        }

        md.append("## Shared mixins\n\n");
        md.append("Behaviours composed into elements via `implements`. An element that lists a ");
        md.append("mixin below exposes all of that mixin's methods.\n\n");
        for (var e : mixins.entrySet()) {
            renderType(md, e.getValue(), 3, false);
        }

        if (base != null) {
            md.append("## Base class\n\n");
            md.append("Every element extends `VaadinElement`; these methods are available on all of them.\n\n");
            renderType(md, base, 3, false);
        }

        Files.createDirectories(OUT.getParent());
        Files.writeString(OUT, md.toString());
        System.out.println("Wrote " + OUT + " (" + elements.size() + " elements, "
                + mixins.size() + " mixins)");
    }

    /**
     * Render the "Test setup" section: the skeleton of a working integration
     * test, then the API of the root-package types it names.
     *
     * <p>The skeleton is prose rather than generated, but everything it relies
     * on — {@code getUrl()}, {@code getView()}, the {@code page} field, the
     * {@code headless} property — is rendered underneath straight from source,
     * so a signature change shows up here.
     */
    static void renderSetup(StringBuilder md, Map<String, TypeDeclaration<?>> setup) {
        if (setup.isEmpty()) return;
        md.append("## Test setup\n\n");
        md.append("A DramaFinder test extends `AbstractBasePlaywrightIT`, which opens a Playwright ");
        md.append("`Page`, navigates it to `getUrl() + getView()`, waits for Vaadin to go idle, and ");
        md.append("closes it again. The `page` field is what every element factory below takes.\n\n");
        md.append("A Spring Boot app extends `spring.SpringPlaywrightIT`, which starts it on a random ");
        md.append("port and builds `getUrl()`; without Spring Boot, extend `AbstractBasePlaywrightIT` ");
        md.append("and override `getUrl()`.\n\n");
        md.append("```java\n");
        md.append("public class MyViewIT extends SpringPlaywrightIT {\n\n");
        md.append("    @Override\n");
        md.append("    public String getView() {\n");
        md.append("        return \"my-view\"; // appended to getUrl() before each test\n");
        md.append("    }\n\n");
        md.append("    @Test\n");
        md.append("    public void filtersTheGrid() {\n");
        md.append("        TextFieldElement.getByLabel(page, \"Name\").setValue(\"ada\");\n");
        md.append("        GridElement.get(page).assertRowCount(1);\n");
        md.append("    }\n");
        md.append("}\n");
        md.append("```\n\n");
        md.append("Notes:\n\n");
        md.append("- `SpringPlaywrightIT` needs `spring-boot-starter-test` (test scope), which a Spring ");
        md.append("Boot project already has; DramaFinder declares Spring `provided` and never adds it.\n");
        md.append("- The browser runs headless unless the `headless` system property or the ");
        md.append("`HEADLESS` environment variable says otherwise.\n");
        md.append("- `setup()` / `cleanup()` are `@BeforeAll` / `@AfterAll` and `setupTest()` / ");
        md.append("`cleanupTest()` are `@BeforeEach` / `@AfterEach`. Overriding one means calling ");
        md.append("`super` — the `page` field is null otherwise.\n");
        md.append("- Element actions (`click`, `setValue`, `selectItem`, ...) return only once the Vaadin ");
        md.append("server round-trip they trigger has finished; see `AutoWait` below to observe an ");
        md.append("in-flight state.\n");
        md.append("- To open another view, use `navigate(ProfileView.class)` and check it with ");
        md.append("`assertAt(ProfileView.class)` (see `RouteNavigation` below) rather than ");
        md.append("`page.navigate(...)` with a hand-built URL.\n");
        md.append("- Playwright's own browser binaries must already be installed.\n\n");
        for (var e : setup.entrySet()) {
            renderType(md, e.getValue(), 3, false, true);
        }
    }

    /** Render the tag → wrapper → factories index table. */
    static void renderIndex(StringBuilder md, Map<String, TypeDeclaration<?>> elements) {
        md.append("## Element index\n\n");
        md.append("Wrapped web-component tag, its wrapper class, and the wrapper's actual ");
        md.append("static factory methods. **Factory methods are not uniform** — an element ");
        md.append("only has the factories listed here (e.g. most fields use `getByLabel`, ");
        md.append("containers use `get`). Do not assume a factory that isn't listed. ");
        md.append("\"+ id, test id\" marks a wrapper that also has `getById` and `getByTestId` ");
        md.append("(each with a `Page` and a `Locator` overload) — fallbacks for a component ");
        md.append("without a user-visible name. Every wrapper is also constructible via ");
        md.append("`new <Name>(Locator)`. The last column is the query that ");
        md.append("`find(page, <Name>.class)` returns (see **Typed queries**); a wrapper ");
        md.append("without one cannot be used with `find`.\n\n");
        md.append("| Web-component tag | Element wrapper | Static factory methods | `find` query |\n");
        md.append("|---|---|---|---|\n");
        // Sort by tag (untagged composites last), then by name.
        elements.entrySet().stream()
                .sorted(Comparator
                        .<Map.Entry<String, TypeDeclaration<?>>, String>comparing(
                                e -> { String t = tagOf(e.getValue()); return t == null ? "￿" : t; })
                        .thenComparing(Map.Entry::getKey))
                .forEach(e -> {
                    TypeDeclaration<?> t = e.getValue();
                    String name = e.getKey();
                    String tag = tagOf(t);
                    List<String> factories = factorySigs(t);
                    boolean byId = factories.contains("getById(Page, String)")
                            && factories.contains("getByTestId(Page, String)");
                    if (byId) {
                        factories.removeIf(f -> f.startsWith("getById(") || f.startsWith("getByTestId("));
                    }
                    md.append("| ").append(tag != null ? "`<" + tag + ">`" : "—")
                      .append(" | [").append(name).append("](#").append(anchor(name)).append(")")
                      .append(" | ")
                      .append(factories.isEmpty()
                              ? (byId ? "" : "*constructor only*")
                              : factories.stream().map(s -> "`" + s + "`").collect(Collectors.joining(", ")))
                      .append(byId ? (factories.isEmpty() ? "+ id, test id" : " + id, test id") : "")
                      .append(" | ")
                      .append(Optional.ofNullable(queryOf(t, elements)).map(q -> "`" + q + "`").orElse("—"))
                      .append(" |\n");
                });
        md.append("\n");
    }

    /**
     * The query class an element binds through {@code Findable<Q>}, following
     * the superclass chain the way Java inheritance does; {@code null} if none.
     */
    static String queryOf(TypeDeclaration<?> t, Map<String, TypeDeclaration<?>> elements) {
        if (!(t instanceof ClassOrInterfaceDeclaration cid)) return null;
        for (var type : cid.getImplementedTypes()) {
            if (type.getNameAsString().equals("Findable")) {
                return type.getTypeArguments()
                        .filter(args -> !args.isEmpty())
                        .map(args -> args.get(0).isClassOrInterfaceType()
                                ? args.get(0).asClassOrInterfaceType().getNameAsString()
                                : args.get(0).asString())
                        .orElse(null);
            }
        }
        for (var parent : cid.getExtendedTypes()) {
            TypeDeclaration<?> p = elements.get(parent.getNameAsString());
            if (p != null) return queryOf(p, elements);
        }
        return null;
    }

    /**
     * Render the "Typed queries" section: how {@code find} works, then the API
     * of every type in the {@code element.query} package.
     */
    static void renderQueries(StringBuilder md, Map<String, TypeDeclaration<?>> queries) {
        if (queries.isEmpty()) return;
        md.append("## Typed queries\n\n");
        md.append("An alternative to the static factories with one grammar for every element: ");
        md.append("`ElementQueries.find(page, X.class)` (or `element.find(X.class)` to search ");
        md.append("inside a component) returns the query listed for `X` in the element index, ");
        md.append("filters narrow it, and a terminal returns the element. Only the filters that ");
        md.append("fit the component compile — `withLabel` on a field, `withText` on a button. ");
        md.append("Every query has `withId`, `withTestId`, `withAttribute`, `withClassName`, `withTheme` and ");
        md.append("`withAccessibleName` (read on the component or its own input, never a nested one); ");
        md.append("filters return new queries, and the result stays a lazy Playwright locator. ");
        md.append("Queries search the light DOM: elements inside a shadow root (a Vaadin component's ");
        md.append("internals) are left out unless `includingShadowDom()` follows `find`. A component ");
        md.append("without an element class is queried by tag, `find(page, \"my-tag\")`, which returns ");
        md.append("`GenericElement`s and offers the label, text and placeholder filters.\n\n");
        md.append("```java\n");
        md.append("import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;\n\n");
        md.append("TextFieldElement name = find(page, TextFieldElement.class).withLabel(\"Name\").single();\n");
        md.append("DialogElement dialog = find(page, DialogElement.class).withAccessibleName(\"Delete account?\").single();\n");
        md.append("dialog.find(ButtonElement.class).withText(\"Delete\").single().click();\n");
        md.append("```\n\n");
        md.append("`withLabel` / `withText` / `withAccessibleName` / `withPlaceholder` match the ");
        md.append("**whole** value, case-sensitively; `withLabelContaining` / `withTextContaining` ");
        md.append("match a case-insensitive substring, as does `withPlaceholderContaining`. Text filters read the component's own ");
        md.append("text: slotted children (icons, tooltips) and shadow-rendered content are left out. ");
        md.append("`single()` fails with a strict-mode error ");
        md.append("when several components match; `first()`, `get(int)`, `all()`, `count()` and ");
        md.append("`exists()` do not.\n\n");
        for (var e : queries.entrySet()) {
            renderType(md, e.getValue(), 3, false);
        }
    }

    /** Public static methods that return the element's own type — i.e. its factory methods. */
    static List<String> factorySigs(TypeDeclaration<?> t) {
        String name = t.getNameAsString();
        return t.getMethods().stream()
                .filter(m -> m.isPublic() && m.isStatic())
                .filter(m -> m.getType().asString().equals(name))
                .map(m -> m.getNameAsString() + "(" + paramTypes(m.getParameters()) + ")")
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    static String paramTypes(List<Parameter> ps) {
        return ps.stream()
                .map(p -> p.getType().asString() + (p.isVarArgs() ? "..." : ""))
                .collect(Collectors.joining(", "));
    }

    /** Render one type: heading, tag, javadoc, hierarchy, constants, constructors, methods, nested types. */
    static void renderType(StringBuilder md, TypeDeclaration<?> t, int level, boolean isElement) {
        renderType(md, t, level, isElement, false);
    }

    /**
     * As above, but {@code includeProtected} also renders the protected surface.
     * Used for the test-setup base class, where protected members
     * ({@code page}, {@code getPage()}, {@code isHeadless()}) are the API a
     * subclass actually writes against.
     */
    static void renderType(StringBuilder md, TypeDeclaration<?> t, int level, boolean isElement,
                           boolean includeProtected) {
        String name = t.getNameAsString();
        md.append("#".repeat(level)).append(" ").append(name);
        String tag = tagOf(t);
        if (tag != null) md.append("  `<").append(tag).append(">`");
        md.append("\n\n");

        firstSentence(t).ifPresent(s -> md.append(s).append("\n\n"));

        // Hierarchy hints.
        List<String> ext = extendedNames(t);
        List<String> impl = implementedNames(t);
        if (t instanceof ClassOrInterfaceDeclaration cid && cid.isAbstract()) {
            md.append("*abstract* ");
        }
        if (!ext.isEmpty()) md.append("**Extends:** ").append(String.join(", ", ext)).append("  \n");
        if (!impl.isEmpty()) md.append("**Implements:** ").append(String.join(", ", impl)).append("  \n");
        if (!ext.isEmpty() || !impl.isEmpty()) md.append("\n");

        // Public constants.
        List<String> constants = t.getFields().stream()
                .filter(f -> f.isPublic() && f.isStatic() && f.isFinal())
                .flatMap(f -> f.getVariables().stream()
                        .map(v -> "`" + f.getElementType().asString() + " " + v.getNameAsString()
                                + v.getInitializer().map(i -> " = " + initializer(i)).orElse("") + "`"))
                .collect(Collectors.toList());
        if (!constants.isEmpty()) {
            md.append("**Constants:** ").append(String.join(", ", constants)).append("\n\n");
        }

        // Protected instance fields — only for the setup base class, where they
        // are inherited API rather than implementation detail.
        if (includeProtected) {
            List<String> fields = t.getFields().stream()
                    .filter(f -> f.isProtected() && !f.isStatic())
                    .flatMap(f -> f.getVariables().stream()
                            .map(v -> "`" + f.getElementType().asString() + " " + v.getNameAsString() + "`"))
                    .collect(Collectors.toList());
            if (!fields.isEmpty()) {
                md.append("**Inherited fields:** ").append(String.join(", ", fields)).append("\n\n");
            }
        }

        // Public constructors.
        List<ConstructorDeclaration> ctors = t.getConstructors().stream()
                .filter(NodeWithModifiersPublic()).collect(Collectors.toList());
        if (!ctors.isEmpty()) {
            md.append("**Constructors:**\n\n");
            for (ConstructorDeclaration c : ctors) {
                md.append("- `").append(ctorSig(c)).append("`");
                firstSentence(c).ifPresent(s -> md.append(" — ").append(s));
                md.append("\n");
            }
            md.append("\n");
        }

        // Public methods, split into static factories and instance methods.
        boolean isIface = t instanceof ClassOrInterfaceDeclaration c2 && c2.isInterface();
        List<MethodDeclaration> methods = t.getMethods().stream()
                .filter(m -> m.isPublic() || (includeProtected && m.isProtected())
                        || (isIface && !m.isStatic() && !m.isPrivate()))
                .filter(GenerateApiReference::includeMethod)
                .collect(Collectors.toList());
        List<MethodDeclaration> statics = methods.stream().filter(MethodDeclaration::isStatic).collect(Collectors.toList());
        List<MethodDeclaration> instance = methods.stream().filter(m -> !m.isStatic()).collect(Collectors.toList());

        if (!statics.isEmpty()) {
            // Only element wrappers have static methods that are factories;
            // the setup base class's statics are JUnit lifecycle hooks.
            md.append(isElement ? "**Static factory methods:**\n\n" : "**Static methods:**\n\n");
            statics.forEach(m -> appendMethod(md, m));
            md.append("\n");
        }
        if (!instance.isEmpty()) {
            md.append("**Methods:**\n\n");
            instance.forEach(m -> appendMethod(md, m));
            md.append("\n");
        }
        if (statics.isEmpty() && instance.isEmpty() && constants.isEmpty() && ctors.isEmpty()) {
            md.append("*Marker interface — composes the mixins listed above; no own methods.*\n\n");
        }

        // Public nested types (e.g. GridElement.RowElement / CellElement).
        List<TypeDeclaration<?>> nested = t.getMembers().stream()
                .filter(m -> m instanceof TypeDeclaration<?>)
                .map(m -> (TypeDeclaration<?>) m)
                .filter(td -> td.isPublic())
                .collect(Collectors.toList());
        for (TypeDeclaration<?> n : nested) {
            // Render nested with a qualified heading so the anchor is unique.
            String saved = n.getNameAsString();
            md.append("#".repeat(level + 1)).append(" ").append(name).append(".").append(saved).append("\n\n");
            firstSentence(n).ifPresent(s -> md.append(s).append("\n\n"));
            n.getMethods().stream()
                    .filter(m -> m.isPublic() && includeMethod(m))
                    .forEach(m -> appendMethod(md, m));
            md.append("\n");
        }
    }

    static void appendMethod(StringBuilder md, MethodDeclaration m) {
        md.append("- `").append(methodSig(m)).append("`");
        if (isDeprecated(m)) md.append(" *(deprecated)*");
        firstSentence(m).ifPresent(s -> md.append(" — ").append(s));
        md.append("\n");
    }

    // ---- signature helpers -------------------------------------------------

    static String methodSig(MethodDeclaration m) {
        // Public is the norm and left implicit; protected is worth spelling out,
        // since it only shows up where a subclass inherits it.
        String typeParams = m.getTypeParameters().isEmpty() ? ""
                : m.getTypeParameters().stream().map(Object::toString)
                        .collect(Collectors.joining(", ", "<", "> "));
        return (m.isProtected() ? "protected " : "")
                + typeParams + m.getType().asString() + " " + m.getNameAsString() + "(" + params(m.getParameters()) + ")";
    }

    /**
     * A constant's initializer, elided when it is too long to read inline —
     * {@code WAIT_FOR_VAADIN_SCRIPT} is a page-long JavaScript concatenation,
     * and its value tells a caller nothing its name does not.
     */
    static String initializer(Expression e) {
        String s = e.toString().replaceAll("\\s+", " ").trim();
        return s.length() <= 60 ? s : "…";
    }

    static String ctorSig(ConstructorDeclaration c) {
        return c.getNameAsString() + "(" + params(c.getParameters()) + ")";
    }

    static String params(List<Parameter> ps) {
        return ps.stream()
                .map(p -> p.getType().asString() + (p.isVarArgs() ? "..." : "") + " " + p.getNameAsString())
                .collect(Collectors.joining(", "));
    }

    // ---- annotation / hierarchy helpers ------------------------------------

    /** Resolve the @PlaywrightElement tag, following constant references within the same type. */
    static String tagOf(TypeDeclaration<?> t) {
        var ann = t.getAnnotationByName("PlaywrightElement");
        if (ann.isEmpty()) return null;
        AnnotationExpr a = ann.get();
        Expression value = null;
        if (a instanceof SingleMemberAnnotationExpr s) value = s.getMemberValue();
        else if (a instanceof NormalAnnotationExpr n) {
            value = n.getPairs().stream().filter(p -> p.getNameAsString().equals("value"))
                    .map(MemberValuePair::getValue).findFirst().orElse(null);
        }
        return resolveString(t, value);
    }

    /** Best-effort constant folding: string literal, or a `FIELD` / `Type.FIELD` reference to a local constant. */
    static String resolveString(TypeDeclaration<?> t, Expression value) {
        if (value == null) return null;
        if (value.isStringLiteralExpr()) return value.asStringLiteralExpr().getValue();
        String constName = null;
        if (value.isNameExpr()) constName = value.asNameExpr().getNameAsString();
        else if (value.isFieldAccessExpr()) constName = value.asFieldAccessExpr().getNameAsString();
        if (constName != null) {
            for (FieldDeclaration f : t.getFields()) {
                for (VariableDeclarator v : f.getVariables()) {
                    if (v.getNameAsString().equals(constName) && v.getInitializer().isPresent()
                            && v.getInitializer().get().isStringLiteralExpr()) {
                        return v.getInitializer().get().asStringLiteralExpr().getValue();
                    }
                }
            }
        }
        return null; // unresolved constant from another class — omit rather than print noise
    }

    static List<String> extendedNames(TypeDeclaration<?> t) {
        if (t instanceof ClassOrInterfaceDeclaration cid) {
            return cid.getExtendedTypes().stream().map(x -> x.getNameAsString()).collect(Collectors.toList());
        }
        return List.of();
    }

    static List<String> implementedNames(TypeDeclaration<?> t) {
        if (t instanceof ClassOrInterfaceDeclaration cid) {
            var list = cid.isInterface() ? cid.getExtendedTypes() : cid.getImplementedTypes();
            if (cid.isInterface()) return List.of(); // handled via extends for interfaces
            return list.stream().map(x -> x.getNameAsString()).collect(Collectors.toList());
        }
        return List.of();
    }

    /**
     * Whether a method belongs in the reference.
     *
     * <p>Anything that is not an override does. Overrides are dropped by default:
     * most are mixin implementations or internal locator hooks, already documented
     * once in the mixin section. Two kinds of override do change what a caller
     * sees, and are kept:
     *
     * <ul>
     *   <li>one carrying Javadoc prose of its own — beyond a bare
     *       {@code inheritDoc} — since an author bothering to describe an override
     *       is the signal that its behaviour differs (e.g. MarkdownElement.getText()
     *       returning trimmed text);</li>
     *   <li>one redefining a concrete VaadinElement method that no mixin declares —
     *       getText/isVisible/click and friends are what a reader otherwise takes
     *       from the "Base class" section, so an element that changes them must
     *       say so even when the override is documented with {@code inheritDoc}.</li>
     * </ul>
     */
    static boolean includeMethod(MethodDeclaration m) {
        if (!isOverride(m)) return true;
        if (firstSentence(m).isPresent()) return true; // documents its own behaviour
        if (MIXIN_METHODS.contains(methodKey(m))) return false; // mixin impl / locator hook
        return BASE_METHODS.contains(methodKey(m));
    }

    /** Name + arity — enough to match an override against the method it overrides. */
    static String methodKey(MethodDeclaration m) {
        return m.getNameAsString() + "/" + m.getParameters().size();
    }

    static boolean isOverride(MethodDeclaration m) {
        return m.getAnnotationByName("Override").isPresent();
    }

    static boolean isDeprecated(MethodDeclaration m) {
        return m.getAnnotationByName("Deprecated").isPresent();
    }

    static java.util.function.Predicate<ConstructorDeclaration> NodeWithModifiersPublic() {
        return c -> c.getModifiers().contains(Modifier.publicModifier());
    }

    // ---- javadoc -----------------------------------------------------------

    static Optional<String> firstSentence(NodeWithJavadoc<?> n) {
        Optional<Javadoc> jd = n.getJavadoc();
        if (jd.isEmpty()) return Optional.empty();
        String text = jd.get().getDescription().toText();
        if (text == null || text.isBlank()) return Optional.empty();
        // Collapse whitespace, stop at the first blank line (before <p> details).
        text = text.replaceAll("\\s+", " ").trim();
        // A bare {@inheritDoc} says nothing of its own — drop it, along with the
        // <p> separating it from any elaboration that follows.
        text = text.replaceAll("^\\{@inheritDoc}\\s*(<p>)?\\s*", "").trim();
        if (text.isBlank()) return Optional.empty();
        // Inline tags as Markdown code, so "{@code <vaadin-grid>}" is not read as HTML.
        text = text.replaceAll("</?(strong|b)>", "**").replaceAll("</?(em|i)>", "*");
        text = inlineTags(text);
        // Truncate at the first real sentence end, skipping "e.g." / "i.e." abbreviations.
        // A ". " inside a code span is not a sentence end.
        boolean inCode = false;
        for (int k = 0; k + 1 < text.length(); k++) {
            char c = text.charAt(k);
            if (c == '`') { inCode = !inCode; continue; }
            if (inCode || c != '.' || text.charAt(k + 1) != ' ') continue;
            String before = text.substring(0, k);
            if (before.endsWith("e.g") || before.endsWith("i.e")) continue;
            text = text.substring(0, k + 1);
            break;
        }
        return Optional.of(text.trim());
    }

    /**
     * Render Javadoc inline tags as Markdown: {@code {@code x}} and
     * {@code {@link #m()}} become {@code `x`} and {@code `m()`}, so a tag name
     * such as {@code <vaadin-grid>} is not swallowed as an HTML tag. A link
     * label is kept as plain text. Braces nest, so {@code {@code Map<K, {V}>}}
     * is read to its matching brace.
     */
    static String inlineTags(String text) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            if (!text.startsWith("{@", i)) {
                out.append(text.charAt(i++));
                continue;
            }
            int depth = 0;
            int end = i;
            for (; end < text.length(); end++) {
                char c = text.charAt(end);
                if (c == '{') depth++;
                else if (c == '}' && --depth == 0) break;
            }
            if (end >= text.length()) { // unbalanced: leave the rest as written
                out.append(text, i, text.length());
                break;
            }
            String body = text.substring(i + 2, end);
            int space = body.indexOf(' ');
            String tag = space < 0 ? body : body.substring(0, space);
            String arg = space < 0 ? "" : body.substring(space + 1).trim();
            out.append(switch (tag) {
                case "code", "literal" -> code(arg);
                case "link", "linkplain", "value" -> linkText(arg);
                default -> arg;
            });
            i = end + 1;
        }
        return out.toString();
    }

    /** The label of a link, or else its target as code ({@code #m()} → {@code m()}, {@code T#m} → {@code T.m}). */
    static String linkText(String arg) {
        int depth = 0;
        for (int k = 0; k < arg.length(); k++) {
            char c = arg.charAt(k);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ' ' && depth == 0) return arg.substring(k + 1).trim();
        }
        if (arg.isEmpty()) return arg;
        String ref = arg.startsWith("#") ? arg.substring(1) : arg.replace('#', '.');
        return code(ref);
    }

    static String code(String s) {
        return s.contains("`") ? "`` " + s + " ``" : "`" + s + "`";
    }

    static String anchor(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }

    static String readVersion() {
        try {
            String pom = Files.readString(REPO.resolve("pom.xml"));
            var m = java.util.regex.Pattern.compile("<version>([^<]+)</version>").matcher(pom);
            if (m.find()) return m.group(1); // first <version> is the project version
        } catch (IOException ignored) {}
        return "";
    }
}

package com.northgates.hrafnavik;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HrafnavikFormatterTest
{
    private final HrafnavikFormatter formatter = new HrafnavikFormatter();

    @Test
    void formatsAllmanBracesAndSortedSingleBlockImports()
    {
        String input = """
            package com.example;
            
            import java.util.List;
            
            import org.springframework.stereotype.Service;
            import com.cherrycake.auth.Role;
            
            import static org.junit.jupiter.api.Assertions.assertEquals;
            
            public class Demo {
                public void run() {
                    String status = "ok";
                    System.out.println(status);
                }
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("import static org.junit.jupiter.api.Assertions.assertEquals;\n\nimport com.cherrycake.auth.Role;\nimport java.util.List;\nimport org.springframework.stereotype.Service;"));
        assertTrue(formatted.contains("public class Demo\n{\n"));
        assertTrue(formatted.contains("    public void run()\n    {\n        String status = \"ok\";\n        System.out.println(status);\n    }"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void formatsInlineShortConstructorsGettersAndNextLineSingleReturnHelpers()
    {
        String input = """
            package com.example;
            
            class AuthController {
                private final AuthService authService;
                private int count;
            
                public AuthController(AuthService authService)
                {
                    this.authService = authService;
                }
            
                public void requestCode(@Valid @RequestBody RequestCodeRequest request)
                {
                    authService.requestCode(request.email());
                }
            
                public void logout(@RequestHeader(value = "Authorization", required = false) String authorization)
                {
                    authService.logout(authorization);
                }
            
                public int count()
                {
                    return count;
                }
            
                private static String normalizeCode(String code) {
                    return code == null ? "" : code.trim().toUpperCase(java.util.Locale.ROOT);
                }
            
                private static String blankToNull(String value) {
                    return value == null || value.isBlank() ? null : value.trim();
                }
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("    public AuthController(AuthService authService) { this.authService = authService; }"));
        assertTrue(formatted.contains("    public void requestCode(@Valid @RequestBody RequestCodeRequest request) { authService.requestCode(request.email()); }"));
        assertTrue(formatted.contains("    public void logout(@RequestHeader(value = \"Authorization\", required = false) String authorization)\n    { authService.logout(authorization); }"));
        assertTrue(formatted.contains("    public int count() { return count; }"));
        assertTrue(formatted.contains("    private static String normalizeCode(String code)\n    { return code == null ? \"\" : code.trim().toUpperCase(java.util.Locale.ROOT); }"));
        assertTrue(formatted.contains("    private static String blankToNull(String value)\n    { return value == null || value.isBlank() ? null : value.trim(); }"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void formatsRecordsWithAllmanParenthesesAndCompactEmptyBody()
    {
        String input = """
            package com.example;
            
            import java.math.BigDecimal;
            import jakarta.validation.constraints.NotBlank;
            import jakarta.validation.constraints.NotNull;
            
            public final class Dtos {
                private Dtos() {}
                public record CategoryRequest(@NotBlank String name, @NotNull Integer sortOrder) {}
                public record AvailabilityRequest(@NotNull Boolean inStock) {}
                private record PriceRow(BigDecimal price, boolean inStock) {}
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("    private Dtos() {}"));
        assertTrue(formatted.contains("    public record CategoryRequest\n    (\n        @NotBlank String name,\n        @NotNull Integer sortOrder\n    ) {}"));
        assertTrue(formatted.contains("    public record AvailabilityRequest(@NotNull Boolean inStock) {}"));
        assertTrue(formatted.contains("    private record PriceRow(BigDecimal price, boolean inStock) {}"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void omitsBracesOnSingleStatementControlFlowAndGuardsDanglingElse()
    {
        String input = """
            package com.example;
            
            import java.util.List;
            
            class Flow {
                void check(int x, boolean flag, List<String> items) {
                    if (x == 0) {
                        throw new IllegalArgumentException("bad");
                    }
                    for (String item : items) {
                        System.out.println(item);
                    }
                    if (flag) {
                        if (x > 1) {
                            System.out.println(x);
                        }
                    } else {
                        System.out.println("fallback");
                    }
                }
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("        if (x == 0)\n            throw new IllegalArgumentException(\"bad\");"));
        assertTrue(formatted.contains("        for (String item : items)\n            System.out.println(item);"));
        // Dangling else must keep braces on the outer `if (flag)` when inner `if` lacks `else`.
        assertTrue(formatted.contains("        if (flag)\n        {\n            if (x > 1)"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void alignsFluentMethodChainsFlushWithoutExtraIndent()
    {
        String input = """
            package com.example;
            
            import java.util.List;
            
            class Chains {
                String findFirst(List<String> items) {
                    return items.stream().filter(s -> !s.isBlank()).findFirst().orElseThrow(() -> new IllegalStateException("none"));
                }
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("        return items.stream()\n        .filter(s -> !s.isBlank())\n        .findFirst()\n        .orElseThrow(() -> new IllegalStateException(\"none\"));"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void formatsShortSingleStatementTryCatchFinallyInline()
    {
        String input = """
            package com.example;
            
            import java.util.List;
            
            class RoleResolver {
                Role resolve(List<String> roles) {
                    try
                    {
                        return Role.valueOf(roles.get(0));
                    }
                    catch (IllegalArgumentException ex)
                    {
                        return Role.CUSTOMER;
                    }
                }
            
                void multi(List<String> roles) {
                    try {
                        String first = roles.get(0);
                        System.out.println(first);
                    } catch (RuntimeException ex) {
                        System.err.println(ex.getMessage());
                        throw ex;
                    } finally {
                        cleanup();
                    }
                }
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("        try { return Role.valueOf(roles.get(0)); }\n        catch (IllegalArgumentException ex) { return Role.CUSTOMER; }"));
        assertTrue(formatted.contains("        try\n        {\n            String first = roles.get(0);"));
        assertTrue(formatted.contains("        catch (RuntimeException ex)\n        {\n            System.err.println(ex.getMessage());"));
        assertTrue(formatted.contains("        finally { cleanup(); }"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void formatsShortEnumsMultiLineEnumsAndAllmanSwitch()
    {
        String input = """
            package com.example;
            
            import java.util.List;
            
            class Styles {
                public enum ExportFormat
                {
                    PDF
                }
            
                public enum GroupBy
                {
                    REGION, MONTH
                }
            
                public enum Role {
                    CUSTOMER(0), VIEWER(1);
                    private final int level;
                    Role(int level) { this.level = level; }
                }
            
                public record Item(List<Long> modifierIds) {
                    public Item {
                        modifierIds = modifierIds == null ? List.of() : modifierIds;
                    }
                }
            
                void appendEscaped(char c, StringBuilder out) {
                    switch(c) {
                        case '&' -> out.append("&amp;");
                        default -> out.append(c);
                    }
                    Runnable r = () -> { out.append('!'); };
                    try {
                        r.run();
                    } catch (IllegalStateException ex) {
                        throw new RuntimeException("Could not generate sales PDF report!", ex);
                    }
                }
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("    public enum ExportFormat { PDF }"));
        assertTrue(formatted.contains("    public enum GroupBy { REGION, MONTH }"));
        assertTrue(formatted.contains("    public enum Role\n    {\n        CUSTOMER(0),\n        VIEWER(1);"));
        assertTrue(formatted.contains("        public Item\n        { modifierIds = modifierIds == null ? List.of() : modifierIds; }"));
        assertTrue(formatted.contains("        switch (c)\n        {\n            case '&' -> out.append(\"&amp;\");\n            default -> out.append(c);\n        }"));
        assertTrue(formatted.contains("        Runnable r = () -> { out.append('!'); };"));
        assertTrue(formatted.contains("        catch (IllegalStateException ex)\n        { throw new RuntimeException(\"Could not generate sales PDF report!\", ex); }"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void wrapsMultiLineControlFlowBodyInAllmanBraces()
    {
        String input = """
            package com.example;
            
            import java.util.List;
            
            class Catalog {
                void addViews(Object row, Object region, List<Object> views, int updated) {
                    if (updated == 0) {
                        throw new IllegalStateException("none");
                    }
                    if (row != null)
                        views.add(new RegionalPriceView(region.toString(), "UZS", row.hashCode(), toLocal(row.hashCode(), 1), true));
                }
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("        if (updated == 0)\n            throw new IllegalStateException(\"none\");"));
        assertTrue(formatted.contains("        if (row != null)\n        {\n            views.add\n            (\n                new RegionalPriceView\n                ("));
        assertTrue(formatted.contains("                )\n            );\n        }\n    }"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void cliCheckAndStdoutWorkOnRealFiles(@TempDir Path tempDir) throws Exception
    {
        Path sample = tempDir.resolve("Sample.java");
        Files.writeString(sample, "class Sample{int add(int a,int b){return a+b;}}");
        assertEquals(1, HrafnavikCli.run(new String[] { "--check", sample.toString() }));
        assertEquals(0, HrafnavikCli.run(new String[] { sample.toString() }));
        assertEquals(0, HrafnavikCli.run(new String[] { "--check", sample.toString() }));
        assertFalse(Files.readString(sample).contains("{ return a + b; }") == false);
    }

    @Test
    void formatsSingleMemberTypesAndSingleLineJavadocComments()
    {
        String input = """
            package com.example;
            
            import org.springframework.http.HttpStatus;
            
            /**
             * 403: the user is signed in but the role does not allow this action.
             */
            public class ForbiddenException extends ApiException
            {
                public ForbiddenException(String message) { super(HttpStatus.FORBIDDEN, message); }
            }
            
            /**
             * First line stays Javadoc.
             * Second line stays Javadoc.
             */
            public interface LoginCodeSender
            {
                void send(String email, String code);
            }
            """;
        String formatted = formatter.format(input);
        assertTrue(formatted.contains("// 403: the user is signed in but the role does not allow this action.\npublic class ForbiddenException extends ApiException\n{ public ForbiddenException(String message) { super(HttpStatus.FORBIDDEN, message); } }"));
        assertTrue(formatted.contains("/**\n * First line stays Javadoc.\n * Second line stays Javadoc.\n */"));
        assertTrue(formatted.contains("public interface LoginCodeSender { void send(String email, String code); }"));
        assertEquals(formatted, formatter.format(formatted));
    }

    @Test
    void formatsAndStaysIdempotentAcrossAllCherryCakeBackendJavaFiles() throws Exception
    {
        Path backendMain = Paths.get("..", "..", "cherrycake-backend", "src", "main", "java").normalize();
        if (!Files.isDirectory(backendMain))
            return;
        List<Path> files;
        try (Stream<Path> walk = Files.walk(backendMain))
        { files = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".java")).toList(); }
        assertFalse(files.isEmpty());
        for (Path file : files)
        {
            String src = Files.readString(file, StandardCharsets.UTF_8);
            String pass1 = formatter.format(src);
            String pass2 = formatter.format(pass1);
            assertEquals(pass1, pass2, "Non-idempotent formatting on " + file);
        }
    }
}
package com.northgates.hrafnavik;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Core formatter facade for North Gates "Hrafnavik" Java Code Style.
 * Parses Java 21 source into an AST, renders it with {@link HrafnavikPrettyPrinterVisitor},
 * preserves the input file's EOL convention (CRLF vs LF), and verifies the formatted output
 * re-parses cleanly with zero syntax errors.
 */
public class HrafnavikFormatter
{
    private final HrafnavikConfig config;
    private final ParserConfiguration parserConfig;

    public HrafnavikFormatter() { this(HrafnavikConfig.defaults()); }

    public HrafnavikFormatter(HrafnavikConfig config)
    {
        this.config = config;
        this.parserConfig = new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
    }

    public String format(String source)
    {
        if (source == null)
            throw new IllegalArgumentException("Source must not be null");
        String eol = detectEol(source);
        JavaParser parser = new JavaParser(parserConfig);
        ParseResult<CompilationUnit> result = parser.parse(source);
        if (!result.isSuccessful() || result.getResult().isEmpty())
            throw new IllegalArgumentException("Cannot parse Java source: " + result.getProblems());
        HrafnavikPrettyPrinterVisitor visitor = new HrafnavikPrettyPrinterVisitor(config);
        result.getResult().get().accept(visitor, null);
        String formatted = visitor.toString().stripTrailing();
        formatted = normalizeEol(formatted, eol);
        // Safety gate: guarantee formatted output always re-parses cleanly.
        ParseResult<CompilationUnit> verify = new JavaParser(parserConfig).parse(formatted);
        if (!verify.isSuccessful() || verify.getResult().isEmpty())
            throw new IllegalStateException("Hrafnavik safety parse failed: " + verify.getProblems());
        return formatted;
    }

    public boolean formatFile(Path path, boolean writeChanges) throws IOException
    {
        String original = Files.readString(path, StandardCharsets.UTF_8);
        String formatted = format(original);
        boolean changed = !original.equals(formatted);
        if (changed && writeChanges)
            Files.writeString(path, formatted, StandardCharsets.UTF_8);
        return changed;
    }

    public static String detectEol(String text)
    {
        int crlf = text.indexOf("\r\n");
        if (crlf >= 0)
            return "\r\n";
        return "\n";
    }

    private static String normalizeEol(String text, String targetEol)
    {
        String unix = text.replace("\r\n", "\n");
        return "\r\n".equals(targetEol) ? unix.replace("\n", "\r\n") : unix;
    }
}
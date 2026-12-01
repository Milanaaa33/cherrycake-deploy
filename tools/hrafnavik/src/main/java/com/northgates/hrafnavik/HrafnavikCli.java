package com.northgates.hrafnavik;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

// CLI entrypoint for North Gates "Hrafnavik" Java Code Formatter.
public final class HrafnavikCli
{
    public static final String VERSION = "1.0.0";
    private HrafnavikCli() {}

    public static void main(String[] args)
    {
        int code = run(args);
        if (code != 0)
            System.exit(code);
    }

    public static int run(String[] args)
    {
        boolean checkOnly = false;
        boolean diffMode = false;
        boolean stdoutMode = false;
        List<Path> targets = new ArrayList<>();
        for (String arg : args)
        {
            switch (arg)
            {
                case "--help", "-h" ->
                {
                    printHelp();
                    return 0;
                }
                case "--version", "-v" ->
                {
                    System.out.println("North Gates \"Hrafnavik\" Java Code Formatter v" + VERSION);
                    return 0;
                }
                case "--check" -> checkOnly = true;
                case "--diff" ->
                {
                    diffMode = true;
                    checkOnly = true;
                }
                case "--stdout" -> stdoutMode = true;
                default -> targets.add(Paths.get(arg));
            }
        }
        if (targets.isEmpty())
        {
            printHelp();
            return 1;
        }
        List<Path> javaFiles;
        try { javaFiles = collectJavaFiles(targets); }
        catch (IOException e)
        {
            System.err.println("[hrafnavik] Failed to scan targets: " + e.getMessage());
            return 2;
        }
        if (javaFiles.isEmpty())
        {
            System.err.println("[hrafnavik] No .java files found in specified path(s).");
            return 1;
        }
        HrafnavikFormatter formatter = new HrafnavikFormatter();
        if (stdoutMode)
        {
            if (javaFiles.size() != 1)
            {
                System.err.println("[hrafnavik] --stdout expects a single .java file.");
                return 2;
            }
            try
            {
                String src = Files.readString(javaFiles.get(0), StandardCharsets.UTF_8);
                System.out.print(formatter.format(src));
                return 0;
            }
            catch (Exception e)
            {
                System.err.println("[hrafnavik] Error formatting " +
                javaFiles.get(0) +
                ": " +
                e.getMessage());
                return 2;
            }
        }
        int changedCount = 0;
        int errorCount = 0;
        for (Path file : javaFiles)
        {
            try
            {
                String original = Files.readString(file, StandardCharsets.UTF_8);
                String formatted = formatter.format(original);
                if (!original.equals(formatted))
                {
                    changedCount++;
                    if (diffMode)
                        printSimpleDiff(file, original, formatted);
                    else if (checkOnly)
                        System.out.println("[needs-format] " + file);
                    else
                    {
                        Files.writeString(file, formatted, StandardCharsets.UTF_8);
                        System.out.println("[formatted] " + file);
                    }
                }
            }
            catch (Exception e)
            {
                errorCount++;
                System.err.println("[error] " + file + ": " + e.getMessage());
            }
        }
        if (errorCount > 0)
            return 2;
        if (checkOnly)
        {
            if (changedCount > 0)
            {
                System.out.println("Hrafnavik check: " + changedCount + " file(s) need formatting.");
                return 1;
            }
            System.out.println("Hrafnavik check: all " +
            javaFiles.size() +
            " file(s) match North Gates style.");
            return 0;
        }
        System.out.println
        (
            "North Gates Hrafnavik formatted " +
            changedCount +
            " of " +
            javaFiles.size() +
            " file(s)."
        );
        return 0;
    }

    private static List<Path> collectJavaFiles(List<Path> targets) throws IOException
    {
        List<Path> files = new ArrayList<>();
        for (Path target : targets)
        {
            if (!Files.exists(target))
                throw new IOException("Path does not exist: " + target);
            if (Files.isDirectory(target))
            {
                try (Stream<Path> walk = Files.walk(target))
                {
                    walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.toString().replace('\\', '/').contains("/target/"))
                    .forEach(files::add);
                }
            }
            else if (target.toString().endsWith(".java"))
                files.add(target);
        }
        files.sort(Comparator.comparing(Path::toString));
        return files;
    }

    private static void printSimpleDiff(Path file, String original, String formatted)
    {
        System.out.println("=== DIFF: " + file + " ===");
        String[] origLines = original.split("\\R", -1);
        String[] fmtLines = formatted.split("\\R", -1);
        int max = Math.max(origLines.length, fmtLines.length);
        int shown = 0;
        for (int i = 0; i < max && shown < 40; i++)
        {
            String a = i < origLines.length ? origLines[i] : "<EOF>";
            String b = i < fmtLines.length ? fmtLines[i] : "<EOF>";
            if (!a.equals(b))
            {
                System.out.println("L" + (i + 1) + " - " + a);
                System.out.println("L" + (i + 1) + " + " + b);
                shown++;
            }
        }
    }

    private static void printHelp()
    {
        System.out.println("North Gates \"Hrafnavik\" Java Code Formatter v" + VERSION);
        System.out.println("Usage:");
        System.out.println("  hrafnavik [--check | --diff | --stdout] <file-or-dir...>");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --check     Check formatting without writing files (exit 1 if unformatted)");
        System.out.println("  --diff      Print line differences without modifying files");
        System.out.println("  --stdout    Print formatted output of a single file to stdout");
        System.out.println("  --version   Show Hrafnavik formatter version");
        System.out.println("  --help      Show this help");
    }
}
package com.northgates.hrafnavik;

import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration;
import com.github.javaparser.printer.configuration.Indentation;
import com.github.javaparser.printer.configuration.PrinterConfiguration;

// Configuration for the North Gates "Hrafnavik" Java Code Formatter.
public final class HrafnavikConfig
{
    public static final int DEFAULT_INDENT_SIZE = 4;
    public static final int DEFAULT_MAX_LINE_LENGTH = 105;
    public static final int DEFAULT_MAX_SINGLE_RETURN_LENGTH = 110;
    public static final int DEFAULT_MAX_INLINE_SINGLE_STMT_LINE_LENGTH = 125;
    public static final int DEFAULT_MAX_INLINE_SINGLE_STMT_BODY_LENGTH = 55;
    public static final int DEFAULT_SQL_CONCAT_WRAP_LENGTH = 90;
    private final int indentSize;
    private final int maxLineLength;
    private final int maxSingleReturnLength;
    private final int maxInlineSingleStmtLineLength;
    private final int maxInlineSingleStmtBodyLength;
    private final int sqlConcatWrapLength;

    public HrafnavikConfig
    (
        int indentSize,
        int maxLineLength,
        int maxSingleReturnLength,
        int sqlConcatWrapLength
    )
    {
        this(indentSize, maxLineLength, maxSingleReturnLength, DEFAULT_MAX_INLINE_SINGLE_STMT_LINE_LENGTH, DEFAULT_MAX_INLINE_SINGLE_STMT_BODY_LENGTH, sqlConcatWrapLength);
    }

    public HrafnavikConfig
    (
        int indentSize,
        int maxLineLength,
        int maxSingleReturnLength,
        int maxInlineSingleStmtLineLength,
        int maxInlineSingleStmtBodyLength,
        int sqlConcatWrapLength
    )
    {
        this.indentSize = indentSize;
        this.maxLineLength = maxLineLength;
        this.maxSingleReturnLength = maxSingleReturnLength;
        this.maxInlineSingleStmtLineLength = maxInlineSingleStmtLineLength;
        this.maxInlineSingleStmtBodyLength = maxInlineSingleStmtBodyLength;
        this.sqlConcatWrapLength = sqlConcatWrapLength;
    }

    public static HrafnavikConfig defaults()
    {
        return new HrafnavikConfig
        (
            DEFAULT_INDENT_SIZE,
            DEFAULT_MAX_LINE_LENGTH,
            DEFAULT_MAX_SINGLE_RETURN_LENGTH,
            DEFAULT_MAX_INLINE_SINGLE_STMT_LINE_LENGTH,
            DEFAULT_MAX_INLINE_SINGLE_STMT_BODY_LENGTH,
            DEFAULT_SQL_CONCAT_WRAP_LENGTH
        );
    }

    public int indentSize() { return indentSize; }

    public int maxLineLength() { return maxLineLength; }

    public int maxSingleReturnLength() { return maxSingleReturnLength; }

    public int maxInlineSingleStmtLineLength() { return maxInlineSingleStmtLineLength; }

    public int maxInlineSingleStmtBodyLength() { return maxInlineSingleStmtBodyLength; }

    public int sqlConcatWrapLength() { return sqlConcatWrapLength; }

    public PrinterConfiguration toPrinterConfiguration()
    {
        return new DefaultPrinterConfiguration().addOption
        (
            new com.github.javaparser.printer.configuration.DefaultConfigurationOption
            (
                DefaultPrinterConfiguration.ConfigOption.INDENTATION,
                new Indentation(Indentation.IndentType.SPACES, indentSize)
            )
        );
    }
}
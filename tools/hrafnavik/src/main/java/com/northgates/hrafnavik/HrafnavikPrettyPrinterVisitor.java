package com.northgates.hrafnavik;

import com.github.javaparser.Position;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.AnnotationDeclaration;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.comments.Comment;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.stmt.SynchronizedStmt;
import com.github.javaparser.ast.stmt.TryStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.printer.DefaultPrettyPrinterVisitor;
import com.github.javaparser.printer.configuration.PrinterConfiguration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * AST pretty-printer implementing the North Gates "Hrafnavik" Java Code Style:
 * <ul>
 *   <li>Alphabetical imports in a single unbroken block (static first, then regular).</li>
 *   <li>Allman braces on types, methods, multi-statement blocks, try/catch/finally, switch, and multi-line lambdas.</li>
 *   <li>Signature Allman parentheses {@code (\n    ...\n)} on records, long/annotated signatures, and complex calls.</li>
 *   <li>Single-return short helper methods formatted on the next line as {@code { return ...; }}.</li>
 *   <li>Braceless single-statement {@code if}/{@code else}/{@code for}/{@code while} with dangling-else safety.</li>
 *   <li>Fluent method chains aligned flush at zero extra indent ({@code .stream().filter()...}).</li>
 * </ul>
 */
public class HrafnavikPrettyPrinterVisitor extends DefaultPrettyPrinterVisitor
{
    private final HrafnavikConfig config;
    private final boolean measureInlineOnly;
    private boolean insideStringConcat;
    private int indentLevel;

    public HrafnavikPrettyPrinterVisitor(HrafnavikConfig config) { this(config, false); }

    private HrafnavikPrettyPrinterVisitor
    (
        HrafnavikConfig config,
        boolean measureInlineOnly
    )
    {
        super(config.toPrinterConfiguration());
        this.config = config;
        this.measureInlineOnly = measureInlineOnly;
    }

    private void indent()
    {
        this.printer.indent();
        indentLevel++;
    }

    private void unindent()
    {
        this.printer.unindent();
        indentLevel = Math.max(0, indentLevel - 1);
    }

    // === compilation unit and imports ===

    @Override
    public void visit(CompilationUnit n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        if (n.getParsed() == com.github.javaparser.ast.Node.Parsedness.UNPARSABLE)
        {
            printer.println("???");
            return;
        }
        n.getPackageDeclaration().ifPresent(pkg -> pkg.accept(this, arg));
        printSortedImports(n.getImports(), arg);
        for (Iterator<TypeDeclaration<?>> it = n.getTypes().iterator(); it.hasNext(); )
        {
            it.next().accept(this, arg);
            printer.println();
            if (it.hasNext())
                printer.println();
        }
        n.getModule().ifPresent(m -> m.accept(this, arg));
        printOrphanCommentsEndingNode(n);
    }

    private void printSortedImports(NodeList<ImportDeclaration> rawImports, Void arg)
    {
        if (rawImports.isEmpty())
            return;
        Map<String, ImportDeclaration> deduped = new LinkedHashMap<>();
        for (ImportDeclaration imp : rawImports)
        {
            String key = (imp.isStatic() ? "static:" : "norm:") + imp.getNameAsString() + (imp.isAsterisk() ? ".*" : "");
            deduped.putIfAbsent(key, imp);
        }
        List<ImportDeclaration> staticImports = new ArrayList<>();
        List<ImportDeclaration> normalImports = new ArrayList<>();
        for (ImportDeclaration imp : deduped.values())
        {
            if (imp.isStatic())
                staticImports.add(imp);
            else
                normalImports.add(imp);
        }
        Comparator<ImportDeclaration> byName = Comparator.comparing(ImportDeclaration::getNameAsString)
        .thenComparing(ImportDeclaration::isAsterisk);
        staticImports.sort(byName);
        normalImports.sort(byName);
        for (ImportDeclaration imp : staticImports)
            imp.accept(this, arg);
        if (!staticImports.isEmpty() && !normalImports.isEmpty())
            printer.println();
        for (ImportDeclaration imp : normalImports)
            imp.accept(this, arg);
        printer.println();
    }

    // === type declarations (Allman braces) ===

    @Override
    public void visit(ClassOrInterfaceDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        printMemberAnnotations(n.getAnnotations(), arg);
        printModifiers(n.getModifiers());
        printer.print(n.isInterface() ? "interface " : "class ");
        n.getName().accept(this, arg);
        printTypeParameters(n.getTypeParameters(), arg);
        if (!n.getExtendedTypes().isEmpty())
        {
            printer.print(" extends ");
            printCommaListInline(n.getExtendedTypes(), arg);
        }
        if (!n.getImplementedTypes().isEmpty())
        {
            printer.print(" implements ");
            printCommaListInline(n.getImplementedTypes(), arg);
        }
        printAllmanClassBody(n, n.getMembers(), false, arg);
    }

    @Override
    public void visit(EnumDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        printMemberAnnotations(n.getAnnotations(), arg);
        printModifiers(n.getModifiers());
        printer.print("enum ");
        n.getName().accept(this, arg);
        if (!n.getImplementedTypes().isEmpty())
        {
            printer.print(" implements ");
            printCommaListInline(n.getImplementedTypes(), arg);
        }
        if (n.getEntries().isEmpty() && n.getMembers().isEmpty() && n.getOrphanComments().isEmpty())
        {
            printer.print(" {}");
            return;
        }
        if (tryPrintInlineSimpleEnum(n))
            return;
        printer.println();
        printer.println("{");
        indent();
        if (!n.getEntries().isEmpty())
        {
            boolean multiLine = n.getEntries().size() > 3 || n.getEntries()
            .stream()
            .anyMatch
            (
                e -> !e.getArguments().isEmpty() || !e.getClassBody().isEmpty() || e.getComment()
                .isPresent()
            );
            for (Iterator<EnumConstantDeclaration> it = n.getEntries().iterator(); it.hasNext(); )
            {
                it.next().accept(this, arg);
                if (it.hasNext())
                {
                    if (multiLine)
                    {
                        printer.print(",");
                        printer.println();
                    }
                    else
                        printer.print(", ");
                }
            }
        }
        if (!n.getMembers().isEmpty())
        {
            printer.println(";");
            printMembersWithSections(n, n.getMembers(), arg);
        }
        else if (!n.getEntries().isEmpty())
            printer.println();
        printOrphanCommentsEndingNode(n);
        unindent();
        printer.print("}");
    }

    private boolean tryPrintInlineSimpleEnum(EnumDeclaration n)
    {
        if (measureInlineOnly || !n.getMembers().isEmpty() || !n.getOrphanComments().isEmpty())
            return false;
        boolean simple = n.getEntries()
        .stream()
        .allMatch
        (
            e -> e.getArguments().isEmpty() && e.getClassBody().isEmpty() && e.getAnnotations().isEmpty() && e.getComment()
            .isEmpty()
        );
        if (!simple)
            return false;
        StringBuilder sb = new StringBuilder(" { ");
        for (int i = 0; i < n.getEntries().size(); i++)
        {
            if (i > 0)
                sb.append(", ");
            sb.append(n.getEntries().get(i).getNameAsString());
        }
        sb.append(" }");
        int currentCol = Math.max(0, printer.getCursor().column - 1);
        if (currentCol + sb.length() > config.maxLineLength())
            return false;
        printer.print(sb.toString());
        return true;
    }

    @Override
    public void visit(AnnotationDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        printMemberAnnotations(n.getAnnotations(), arg);
        printModifiers(n.getModifiers());
        printer.print("@interface ");
        n.getName().accept(this, arg);
        printAllmanClassBody(n, n.getMembers(), false, arg);
    }

    @Override
    public void visit(RecordDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        printMemberAnnotations(n.getAnnotations(), arg);
        printModifiers(n.getModifiers());
        printer.print("record ");
        n.getName().accept(this, arg);
        printTypeParameters(n.getTypeParameters(), arg);
        boolean expandParams = shouldExpandRecordParams(n);
        printParamList(n.getParameters(), expandParams, arg);
        if (!n.getImplementedTypes().isEmpty())
        {
            printer.print(" implements ");
            printCommaListInline(n.getImplementedTypes(), arg);
        }
        boolean emptyBody = n.getMembers().isEmpty() && n.getOrphanComments().isEmpty();
        if (emptyBody)
        {
            printer.print(" {}");
            return;
        }
        printAllmanClassBody(n, n.getMembers(), expandParams, arg);
    }

    @Override
    public void visit(CompactConstructorDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        printMemberAnnotations(n.getAnnotations(), arg);
        printModifiers(n.getModifiers());
        n.getName().accept(this, arg);
        if (!n.getThrownExceptions().isEmpty())
        {
            printer.print(" throws ");
            printCommaListInline(n.getThrownExceptions(), arg);
        }
        BlockStmt body = n.getBody();
        if (body.isEmpty() && body.getOrphanComments().isEmpty())
        {
            printer.print(" {}");
            return;
        }
        printBlockOrInlineSingleStmt(body, false, arg);
    }

    @Override
    public void visit(InitializerDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        if (n.isStatic())
        {
            printer.print("static");
            printBlockOrInlineSingleStmt(n.getBody(), false, arg);
            return;
        }
        printAllmanBlock(n.getBody(), arg);
    }

    private void printAllmanClassBody
    (
        Node owner,
        NodeList<BodyDeclaration<?>> members,
        boolean expandHeader,
        Void arg
    )
    {
        if (members.isEmpty() && owner.getOrphanComments().isEmpty())
        {
            printer.print(" {}");
            return;
        }
        if (!measureInlineOnly && members.size() == 1 && owner.getOrphanComments().isEmpty())
        {
            BodyDeclaration<?> only = members.get(0);
            if (only.getComment().isEmpty())
            {
                String memberRendered = renderFullNode(only, indentLevel + 1).trim();
                if (!memberRendered.contains("\n") && !memberRendered.contains("\r"))
                {
                    String line = "{ " + memberRendered + " }";
                    int currentCol = Math.max(0, printer.getCursor().column - 1);
                    int indentCols = indentLevel * config.indentSize();
                    if (!expandHeader && memberRendered.length() <= config.maxInlineSingleStmtBodyLength() && currentCol + 1 + line.length() <= config.maxInlineSingleStmtLineLength())
                    {
                        printer.print(" " + line);
                        return;
                    }
                    if (indentCols + line.length() <= config.maxSingleReturnLength())
                    {
                        printer.println();
                        printer.print(line);
                        return;
                    }
                }
            }
        }
        printer.println();
        printer.println("{");
        indent();
        printMembersWithSections(owner, members, arg);
        printOrphanCommentsEndingNode(owner);
        unindent();
        printer.print("}");
    }

    private void printMembersWithSections(Node owner, NodeList<BodyDeclaration<?>> members, Void arg)
    {
        for (int i = 0; i < members.size(); i++)
        {
            BodyDeclaration<?> member = members.get(i);
            boolean hadOrphan = printOrphanCommentsBeforeNode(owner, member);
            if (hadOrphan && i > 0)
                printer.println();
            member.accept(this, arg);
            if (i < members.size() - 1)
            {
                BodyDeclaration<?> next = members.get(i + 1);
                boolean bothCompactFields = member.isFieldDeclaration() && next.isFieldDeclaration() && member.asFieldDeclaration()
                .isStatic() == next.asFieldDeclaration().isStatic() && member.getComment().isEmpty() && next.getComment()
                .isEmpty();
                boolean bothSingleLineMethods = isSingleLineRender(member) && isSingleLineRender(next);
                printer.println();
                if (!bothCompactFields && !bothSingleLineMethods)
                    printer.println();
            }
            else
                printer.println();
        }
    }

    @Override
    public void visit(com.github.javaparser.ast.comments.JavadocComment n, Void arg)
    {
        String singleLine = extractSingleLineSimpleJavadoc(n.getContent());
        if (singleLine != null)
        {
            printer.print("// ");
            printer.println(singleLine);
            return;
        }
        String content = n.getContent();
        if (!content.contains("\n") && !content.contains("\r"))
        {
            printer.print("/** ");
            printer.print(content.trim());
            printer.println(" */");
            return;
        }
        super.visit(n, arg);
    }

    private static String extractSingleLineSimpleJavadoc(String rawContent)
    {
        String[] lines = rawContent.split("\\r?\\n");
        String singleLine = null;
        for (String line : lines)
        {
            String cleaned = line.trim();
            if (cleaned.startsWith("*"))
                cleaned = cleaned.substring(1).trim();
            if (cleaned.isEmpty())
                continue;
            if (singleLine != null)
                return null;
            singleLine = cleaned;
        }
        if (singleLine == null || singleLine.startsWith("@") || singleLine.contains("{@") || singleLine.contains("<"))
            return null;
        return singleLine;
    }

    // === constructors and methods ===

    @Override
    public void visit(ConstructorDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        printMemberAnnotations(n.getAnnotations(), arg);
        printModifiers(n.getModifiers());
        printTypeParameters(n.getTypeParameters(), arg);
        n.getName().accept(this, arg);
        int currentCol = Math.max(0, printer.getCursor().column - 1);
        boolean expandParams = shouldExpandExecutableParams
        (
            n.getParameters(),
            currentCol + n.getNameAsString().length()
        );
        printParamList(n.getParameters(), expandParams, arg);
        if (!n.getThrownExceptions().isEmpty())
        {
            printer.print(" throws ");
            printCommaListInline(n.getThrownExceptions(), arg);
        }
        BlockStmt body = n.getBody();
        if (body.isEmpty() && body.getOrphanComments().isEmpty() && !expandParams)
        {
            printer.print(" {}");
            return;
        }
        if (tryPrintSingleStmtBody(body, expandParams))
            return;
        printAllmanBlock(body, arg);
    }

    @Override
    public void visit(MethodDeclaration n, Void arg)
    {
        printComment(n.getComment(), arg);
        printMemberAnnotations(n.getAnnotations(), arg);
        printModifiers(n.getModifiers());
        printTypeParameters(n.getTypeParameters(), arg);
        n.getType().accept(this, arg);
        printer.print(" ");
        n.getName().accept(this, arg);
        int currentCol = Math.max(0, printer.getCursor().column - 1);
        boolean expandParams = shouldExpandExecutableParams(n.getParameters(), currentCol);
        printParamList(n.getParameters(), expandParams, arg);
        if (!n.getThrownExceptions().isEmpty())
        {
            printer.print(" throws ");
            printCommaListInline(n.getThrownExceptions(), arg);
        }
        if (n.getBody().isEmpty())
        {
            printer.print(";");
            return;
        }
        BlockStmt body = n.getBody().get();
        if (tryPrintSingleStmtBody(body, expandParams))
            return;
        if (body.isEmpty() && body.getOrphanComments().isEmpty() && !expandParams)
        {
            printer.print(" {}");
            return;
        }
        printAllmanBlock(body, arg);
    }

    private boolean isCompoundStatement(Statement s)
    {
        return s.isBlockStmt() || s.isIfStmt() || s.isForStmt() || s.isForEachStmt() || s.isWhileStmt() || s.isDoStmt() || s.isSwitchStmt() || s.isTryStmt() || s.isSynchronizedStmt() || s.isLocalClassDeclarationStmt() || s.isLocalRecordDeclarationStmt();
    }

    private boolean tryPrintSingleStmtBody(BlockStmt body, boolean expandHeader)
    {
        if (measureInlineOnly || body.getComment().isPresent() || body.getStatements().size() != 1 || !body.getOrphanComments()
        .isEmpty())
            return false;
        Statement only = body.getStatement(0);
        if (only.getComment().isPresent() || isCompoundStatement(only))
            return false;
        String stmtStr = renderInline(only);
        if (stmtStr.contains("\n") || stmtStr.contains("\r"))
            return false;
        String line = "{ " + stmtStr + " }";
        int currentCol = Math.max(0, printer.getCursor().column - 1);
        int indentCols = indentLevel * config.indentSize();
        boolean canSameLine = !expandHeader && stmtStr.length() <= config.maxInlineSingleStmtBodyLength() && currentCol + 1 + line.length() <= config.maxInlineSingleStmtLineLength();
        boolean canNextLine = indentCols + line.length() <= config.maxSingleReturnLength();
        if (!canSameLine && !canNextLine)
            return false;
        if (rendersMultiLine(only, indentLevel + 1))
            return false;
        if (canSameLine)
        {
            printer.print(" " + line);
            return true;
        }
        printer.println();
        printer.print(line);
        return true;
    }

    // === statements (Allman blocks and braceless single-statement control flow) ===

    @Override
    public void visit(BlockStmt n, Void arg) { printAllmanBlock(n, arg); }

    private void printAllmanBlock(BlockStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printer.println();
        printer.print("{");
        if (!n.getStatements().isEmpty() || !n.getOrphanComments().isEmpty())
        {
            printer.println();
            indent();
            for (Statement s : n.getStatements())
            {
                s.accept(this, arg);
                printer.println();
            }
            printOrphanCommentsEndingNode(n);
            unindent();
        }
        else
            printer.println();
        printer.print("}");
    }

    @Override
    public void visit(IfStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        printer.print("if (");
        n.getCondition().accept(this, arg);
        printer.print(")");
        boolean hasElse = n.getElseStmt().isPresent();
        printControlFlowBody(n.getThenStmt(), hasElse, arg);
        if (hasElse)
        {
            Statement elseStmt = n.getElseStmt().get();
            printer.println();
            printer.print("else");
            if (elseStmt instanceof IfStmt elseIf)
            {
                printer.print(" ");
                elseIf.accept(this, arg);
            }
            else
                printControlFlowBody(elseStmt, false, arg);
        }
    }

    @Override
    public void visit(ForStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        printer.print("for (");
        printCommaListInline(n.getInitialization(), arg);
        printer.print("; ");
        n.getCompare().ifPresent(c -> c.accept(this, arg));
        printer.print("; ");
        printCommaListInline(n.getUpdate(), arg);
        printer.print(")");
        printControlFlowBody(n.getBody(), false, arg);
    }

    @Override
    public void visit(ForEachStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        printer.print("for (");
        n.getVariable().accept(this, arg);
        printer.print(" : ");
        n.getIterable().accept(this, arg);
        printer.print(")");
        printControlFlowBody(n.getBody(), false, arg);
    }

    @Override
    public void visit(WhileStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        printer.print("while (");
        n.getCondition().accept(this, arg);
        printer.print(")");
        printControlFlowBody(n.getBody(), false, arg);
    }

    private void printControlFlowBody(Statement body, boolean hasFollowingElse, Void arg)
    {
        Statement unwrapped = unwrapSingleStatement(body);
        if (canOmitBraces(body, unwrapped, hasFollowingElse))
        {
            printer.println();
            indent();
            unwrapped.accept(this, arg);
            unindent();
            return;
        }
        if (body instanceof BlockStmt block)
        {
            printAllmanBlock(block, arg);
            return;
        }
        printer.println();
        printer.println("{");
        indent();
        body.accept(this, arg);
        printer.println();
        unindent();
        printer.print("}");
    }

    @Override
    public void visit(TryStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        printer.print("try");
        if (!n.getResources().isEmpty())
        {
            printer.print(" (");
            for (Iterator<Expression> it = n.getResources().iterator(); it.hasNext(); )
            {
                it.next().accept(this, arg);
                if (it.hasNext())
                    printer.print("; ");
            }
            printer.print(")");
        }
        printBlockOrInlineSingleStmt(n.getTryBlock(), n.getResources().size() > 1, arg);
        for (CatchClause cc : n.getCatchClauses())
        {
            printer.println();
            cc.accept(this, arg);
        }
        n.getFinallyBlock()
        .ifPresent
        (
            fb ->
            {
                printer.println();
                printer.print("finally");
                printBlockOrInlineSingleStmt(fb, false, arg);
            }
        );
    }

    @Override
    public void visit(CatchClause n, Void arg)
    {
        printComment(n.getComment(), arg);
        printer.print("catch (");
        n.getParameter().accept(this, arg);
        printer.print(")");
        printBlockOrInlineSingleStmt(n.getBody(), false, arg);
    }

    @Override
    public void visit(SynchronizedStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        printer.print("synchronized (");
        n.getExpression().accept(this, arg);
        printer.print(")");
        printBlockOrInlineSingleStmt(n.getBody(), false, arg);
    }

    private void printBlockOrInlineSingleStmt(BlockStmt body, boolean expandHeader, Void arg)
    {
        if (tryPrintSingleStmtBody(body, expandHeader))
            return;
        printAllmanBlock(body, arg);
    }

    @Override
    public void visit(SwitchStmt n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        printer.print("switch (");
        n.getSelector().accept(this, arg);
        printer.print(")");
        printer.println();
        printer.println("{");
        indent();
        for (SwitchEntry entry : n.getEntries())
        {
            entry.accept(this, arg);
            printer.println();
        }
        printOrphanCommentsEndingNode(n);
        unindent();
        printer.print("}");
    }

    @Override
    public void visit(SwitchEntry n, Void arg)
    {
        printOrphanCommentsBeforeThisNode(n);
        printComment(n.getComment(), arg);
        if (n.getLabels().isEmpty())
            printer.print("default");
        else
        {
            printer.print("case ");
            printCommaListInline(n.getLabels(), arg);
            if (n.isDefault())
                printer.print(", default");
        }
        n.getGuard()
        .ifPresent
        (
            guard ->
            {
                printer.print(" when ");
                guard.accept(this, arg);
            }
        );
        if (n.getType() == SwitchEntry.Type.STATEMENT_GROUP)
        {
            printer.print(":");
            if (!n.getStatements().isEmpty())
            {
                printer.println();
                indent();
                for (int i = 0; i < n.getStatements().size(); i++)
                {
                    if (i > 0)
                        printer.println();
                    n.getStatements().get(i).accept(this, arg);
                }
                unindent();
            }
            return;
        }
        printer.print(" ->");
        if (n.getStatements().size() == 1)
        {
            Statement only = n.getStatements().get(0);
            if (only instanceof BlockStmt block)
            {
                printBlockOrInlineSingleStmt(block, false, arg);
                return;
            }
            if (only.getComment().isEmpty() && !isCompoundStatement(only))
            {
                String stmtStr = renderInline(only);
                int currentCol = Math.max(0, printer.getCursor().column - 1);
                if (!stmtStr.contains("\n") && !stmtStr.contains("\r") && currentCol + 1 + stmtStr.length() <= config.maxInlineSingleStmtLineLength())
                {
                    printer.print(" " + stmtStr);
                    return;
                }
            }
        }
        if (!n.getStatements().isEmpty())
        {
            printer.println();
            indent();
            for (int i = 0; i < n.getStatements().size(); i++)
            {
                if (i > 0)
                    printer.println();
                n.getStatements().get(i).accept(this, arg);
            }
            unindent();
        }
    }

    // === lambdas, method calls, constructors, and string concatenation ===

    @Override
    public void visit(LambdaExpr n, Void arg)
    {
        printComment(n.getComment(), arg);
        NodeList<Parameter> params = n.getParameters();
        boolean printParens = n.isEnclosingParameters() || params.size() != 1 || params.get(0)
        .getAnnotations()
        .isNonEmpty() || !params.get(0).getType().isUnknownType();
        if (printParens)
            printer.print("(");
        printCommaListInline(params, arg);
        if (printParens)
            printer.print(")");
        printer.print(" ->");
        Statement body = n.getBody();
        if (body instanceof BlockStmt block)
        {
            if (block.isEmpty() && block.getOrphanComments().isEmpty())
                printer.print(" {}");
            else
                printBlockOrInlineSingleStmt(block, false, arg);
        }
        else if (body instanceof ExpressionStmt exprStmt)
        {
            printer.print(" ");
            exprStmt.getExpression().accept(this, arg);
        }
        else
        {
            printer.print(" ");
            body.accept(this, arg);
        }
    }

    @Override
    public void visit(MethodCallExpr n, Void arg)
    {
        printComment(n.getComment(), arg);
        if (!measureInlineOnly)
        {
            List<MethodCallExpr> chain = collectChain(n);
            if (shouldBreakChain(chain))
            {
                printBrokenChain(chain, arg);
                return;
            }
        }
        printSingleMethodCall(n, arg);
    }

    private void printSingleMethodCall(MethodCallExpr call, Void arg)
    {
        call.getScope()
        .ifPresent
        (
            scope ->
            {
                scope.accept(this, arg);
                printer.print(".");
            }
        );
        printTypeArgs(call, arg);
        call.getName().accept(this, arg);
        int currentCol = Math.max(0, printer.getCursor().column - 1);
        boolean expand = shouldExpandCallArgs(call.getArguments(), currentCol);
        printExpressionArgList(call.getArguments(), expand, arg);
    }

    private List<MethodCallExpr> collectChain(MethodCallExpr tail)
    {
        List<MethodCallExpr> reversed = new ArrayList<>();
        MethodCallExpr cursor = tail;
        while (cursor != null)
        {
            reversed.add(cursor);
            Optional<Expression> scope = cursor.getScope();
            if (scope.isPresent() && scope.get() instanceof MethodCallExpr prev)
                cursor = prev;
            else
                break;
        }
        List<MethodCallExpr> ordered = new ArrayList<>(reversed.size());
        for (int i = reversed.size() - 1; i >= 0; i--)
            ordered.add(reversed.get(i));
        return ordered;
    }

    private boolean shouldBreakChain(List<MethodCallExpr> chain)
    {
        if (chain.size() < 2)
            return false;
        for (MethodCallExpr call : chain)
        {
            String name = call.getNameAsString();
            if ("stream".equals(name) || "parallelStream".equals(name))
                return true;
        }
        String firstInline = renderInline(chain.get(0));
        if (firstInline.contains("\n") || firstInline.contains("\r"))
            return true;
        int currentCol = Math.max(0, printer.getCursor().column - 1);
        String fullInline = renderInline(chain.get(chain.size() - 1));
        if (fullInline.contains("\n") || fullInline.contains("\r"))
            return true;
        return currentCol + fullInline.length() > config.maxLineLength() || chain.size() >= 4;
    }

    private void printBrokenChain(List<MethodCallExpr> chain, Void arg)
    {
        MethodCallExpr first = chain.get(0);
        printSingleMethodCall(first, arg);
        for (int i = 1; i < chain.size(); i++)
        {
            MethodCallExpr step = chain.get(i);
            printer.println();
            printer.print(".");
            printTypeArgs(step, arg);
            step.getName().accept(this, arg);
            int col = Math.max(0, printer.getCursor().column - 1);
            boolean expand = shouldExpandCallArgs(step.getArguments(), col);
            printExpressionArgList(step.getArguments(), expand, arg);
        }
    }

    @Override
    public void visit(ObjectCreationExpr n, Void arg)
    {
        printComment(n.getComment(), arg);
        if (n.hasScope())
        {
            n.getScope().get().accept(this, arg);
            printer.print(".");
        }
        printer.print("new ");
        printTypeArgs(n, arg);
        if (!n.getTypeArguments().isEmpty())
            printer.print(" ");
        n.getType().accept(this, arg);
        int currentCol = Math.max(0, printer.getCursor().column - 1);
        boolean expand = shouldExpandCallArgs(n.getArguments(), currentCol);
        printExpressionArgList(n.getArguments(), expand, arg);
        if (n.getAnonymousClassBody().isPresent())
        {
            printer.println();
            printer.println("{");
            indent();
            printMembersWithSections
            (
                n,
                n.getAnonymousClassBody().get(),
                arg
            );
            unindent();
            printer.print("}");
        }
    }

    @Override
    public void visit(BinaryExpr n, Void arg)
    {
        if (!measureInlineOnly && !insideStringConcat && n.getOperator() == BinaryExpr.Operator.PLUS)
        {
            List<Expression> parts = collectStringPlusParts(n);
            if (parts != null)
            {
                String inline = renderInline(n);
                int currentCol = Math.max(0, printer.getCursor().column - 1);
                if (currentCol + inline.length() > config.maxLineLength() || inline.length() > config.sqlConcatWrapLength())
                {
                    insideStringConcat = true;
                    try
                    {
                        for (int i = 0; i < parts.size(); i++)
                        {
                            parts.get(i).accept(this, arg);
                            if (i < parts.size() - 1)
                                printer.println(" +");
                        }
                    }
                    finally { insideStringConcat = false; }
                    return;
                }
            }
        }
        super.visit(n, arg);
    }

    private List<Expression> collectStringPlusParts(BinaryExpr root)
    {
        List<Expression> parts = new ArrayList<>();
        collectPlusRecursive(root, parts);
        if (parts.size() < 2)
            return null;
        int literalCount = 0;
        for (Expression p : parts)
        {
            if (p.isStringLiteralExpr())
                literalCount++;
        }
        return literalCount >= 2 ? parts : null;
    }

    private void collectPlusRecursive(Expression expr, List<Expression> out)
    {
        if (expr instanceof BinaryExpr bin && bin.getOperator() == BinaryExpr.Operator.PLUS)
        {
            collectPlusRecursive(bin.getLeft(), out);
            collectPlusRecursive(bin.getRight(), out);
        }
        else
            out.add(expr);
    }

    // === Allman parentheses helpers ===

    private boolean shouldExpandRecordParams(RecordDeclaration n)
    {
        NodeList<Parameter> params = n.getParameters();
        if (params.size() <= 1)
            return false;
        if (n.isPublic() || params.size() >= 3)
            return true;
        for (Parameter p : params)
        {
            if (!p.getAnnotations().isEmpty() || p.getComment().isPresent())
                return true;
        }
        String singleLine = renderInlineParams(params);
        return singleLine.length() + 45 > config.maxLineLength();
    }

    private boolean shouldExpandExecutableParams(NodeList<Parameter> params, int columnPrefix)
    {
        if (params.size() <= 1)
            return false;
        for (Parameter p : params)
        {
            if (p.getComment().isPresent())
                return true;
        }
        String inline = renderInlineParams(params);
        if (columnPrefix + inline.length() > config.maxLineLength())
            return true;
        int annotatedCount = 0;
        for (Parameter p : params)
        {
            if (!p.getAnnotations().isEmpty())
                annotatedCount++;
        }
        return params.size() >= 3 && annotatedCount >= 2;
    }

    private boolean shouldExpandCallArgs(NodeList<Expression> args, int columnPrefix)
    {
        if (args.isEmpty())
            return false;
        if (args.size() == 1)
        {
            Expression only = args.get(0);
            String inline = renderInline(only);
            if (inline.contains("\n") || inline.contains("\r"))
                return true;
            return !measureInlineOnly && rendersMultiLine(only, indentLevel + 1);
        }
        int nestedComplex = 0;
        for (Expression e : args)
        {
            if (e.getComment().isPresent() || e instanceof LambdaExpr || isMultiLineStringExpr(e))
                return true;
            if (e instanceof ObjectCreationExpr || (e instanceof MethodCallExpr mc && collectChain(mc)
            .size() >= 2))
                nestedComplex++;
            String rendered = renderInline(e);
            if (rendered.contains("\n") || rendered.contains("\r"))
                return true;
        }
        if (nestedComplex > 0)
            return true;
        String inline = renderInlineArgs(args);
        return columnPrefix + inline.length() > config.maxLineLength();
    }

    private boolean isMultiLineStringExpr(Expression expr)
    {
        if (!(expr instanceof BinaryExpr bin) || bin.getOperator() != BinaryExpr.Operator.PLUS)
            return false;
        List<Expression> parts = collectStringPlusParts(bin);
        if (parts == null)
            return false;
        return renderInline(expr).length() > config.sqlConcatWrapLength();
    }

    private void printParamList(NodeList<Parameter> params, boolean expand, Void arg)
    {
        if (params.isEmpty())
        {
            printer.print("()");
            return;
        }
        if (!expand)
        {
            printer.print("(");
            printCommaListInline(params, arg);
            printer.print(")");
            return;
        }
        printer.println();
        printer.println("(");
        indent();
        for (int i = 0; i < params.size(); i++)
        {
            Parameter p = params.get(i);
            p.accept(this, arg);
            if (i < params.size() - 1)
                printer.println(",");
            else
                printer.println();
        }
        unindent();
        printer.print(")");
    }

    private void printExpressionArgList(NodeList<Expression> args, boolean expand, Void arg)
    {
        if (args.isEmpty())
        {
            printer.print("()");
            return;
        }
        if (!expand)
        {
            printer.print("(");
            for (int i = 0; i < args.size(); i++)
            {
                if (i > 0)
                    printer.print(", ");
                args.get(i).accept(this, arg);
            }
            printer.print(")");
            return;
        }
        printer.println();
        printer.println("(");
        indent();
        for (int i = 0; i < args.size(); i++)
        {
            args.get(i).accept(this, arg);
            if (i < args.size() - 1)
                printer.println(",");
            else
                printer.println();
        }
        unindent();
        printer.print(")");
    }

    // === inline rendering & brace omission helpers ===

    private String renderInline(Node node)
    {
        HrafnavikPrettyPrinterVisitor inlineVisitor = new HrafnavikPrettyPrinterVisitor(config, true);
        node.accept(inlineVisitor, null);
        return inlineVisitor.toString();
    }

    private String renderInlineParams(NodeList<Parameter> params)
    {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < params.size(); i++)
        {
            if (i > 0)
                sb.append(", ");
            sb.append(renderInline(params.get(i)));
        }
        sb.append(")");
        return sb.toString();
    }

    private String renderInlineArgs(NodeList<Expression> args)
    {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < args.size(); i++)
        {
            if (i > 0)
                sb.append(", ");
            sb.append(renderInline(args.get(i)));
        }
        sb.append(")");
        return sb.toString();
    }

    private boolean isSingleLineRender(Node node)
    {
        String rendered = renderInline(node);
        return !rendered.contains("\n") && !rendered.contains("\r") && rendered.length() <= config.maxSingleReturnLength();
    }

    private void printCommaListInline(NodeList<? extends Node> nodes, Void arg)
    {
        for (int i = 0; i < nodes.size(); i++)
        {
            if (i > 0)
                printer.print(", ");
            nodes.get(i).accept(this, arg);
        }
    }

    private static Statement unwrapSingleStatement(Statement stmt)
    {
        if (stmt instanceof BlockStmt block && block.getStatements().size() == 1 && block.getOrphanComments()
        .isEmpty())
            return block.getStatement(0);
        return stmt;
    }

    private boolean canOmitBraces(Statement original, Statement unwrapped, boolean hasFollowingElse)
    {
        if (measureInlineOnly)
            return false;
        if (original instanceof BlockStmt block && (block.getStatements().size() != 1 || !block.getOrphanComments()
        .isEmpty()))
            return false;
        if (unwrapped instanceof BlockStmt || unwrapped instanceof TryStmt)
            return false;
        if (unwrapped.isLocalClassDeclarationStmt() || unwrapped.isLocalRecordDeclarationStmt() || unwrapped.isLabeledStmt())
            return false;
        if (unwrapped instanceof ExpressionStmt es && es.getExpression().isVariableDeclarationExpr())
            return false;
        if (unwrapped.isSwitchStmt())
            return false;
        if (hasFollowingElse && hasOpenIfWithoutElse(unwrapped))
            return false;
        if (rendersMultiLine(unwrapped, indentLevel + 1))
            return false;
        return true;
    }

    private boolean rendersMultiLine(Node node, int probeIndentLevels)
    {
        String rendered = renderFullNode(node, probeIndentLevels);
        return rendered.contains("\n") || rendered.contains("\r");
    }

    private String renderFullNode(Node node, int probeIndentLevels)
    {
        HrafnavikPrettyPrinterVisitor probe = new HrafnavikPrettyPrinterVisitor(config, false);
        for (int i = 0; i < probeIndentLevels; i++)
            probe.indent();
        probe.printer.println();
        node.accept(probe, null);
        String out = probe.toString();
        int firstNl = out.indexOf('\n');
        return firstNl >= 0 ? out.substring(firstNl + 1) : out;
    }

    private static boolean hasOpenIfWithoutElse(Statement stmt)
    {
        if (stmt instanceof IfStmt innerIf)
        {
            if (innerIf.getElseStmt().isEmpty())
                return true;
            return hasOpenIfWithoutElse(innerIf.getElseStmt().get());
        }
        if (stmt instanceof ForStmt fs)
            return hasOpenIfWithoutElse(fs.getBody());
        if (stmt instanceof ForEachStmt fes)
            return hasOpenIfWithoutElse(fes.getBody());
        if (stmt instanceof WhileStmt ws)
            return hasOpenIfWithoutElse(ws.getBody());
        return false;
    }

    // === orphan comment helpers (since super's helpers are private) ===

    private void printOrphanCommentsBeforeThisNode(Node node)
    {
        if (node.getParentNode().isEmpty())
            return;
        printOrphanCommentsBeforeNode
        (
            node.getParentNode().get(),
            node
        );
    }

    private boolean printOrphanCommentsBeforeNode(Node parent, Node child)
    {
        if (parent.getOrphanComments().isEmpty() || child.getRange().isEmpty())
            return false;
        if (child instanceof Comment)
            return false;
        Position childBegin = child.getRange().get().begin;
        List<Comment> commentsToPrint = new ArrayList<>();
        for (Comment comment : parent.getOrphanComments())
        {
            if (comment.getRange().isEmpty())
                continue;
            Position cPos = comment.getRange().get().begin;
            if (cPos.isBefore(childBegin) && !isBeforePreviousSibling(parent, child, cPos))
                commentsToPrint.add(comment);
        }
        commentsToPrint.sort(Comparator.comparing(c -> c.getRange().get().begin));
        for (Comment c : commentsToPrint)
            c.accept(this, null);
        return !commentsToPrint.isEmpty();
    }

    private static boolean isBeforePreviousSibling(Node parent, Node currentChild, Position commentPos)
    {
        for (Node sibling : parent.getChildNodes())
        {
            if (sibling == currentChild)
                break;
            if (sibling instanceof Comment)
                continue;
            if (sibling.getRange().isPresent() && commentPos.isBefore(sibling.getRange().get().begin))
                return true;
            if (sibling.getRange().isPresent() && commentPos.isBefore(sibling.getRange().get().end))
                return true;
        }
        return false;
    }

    private void printOrphanCommentsEndingNode(Node node)
    {
        List<Comment> orphans = new ArrayList<>(node.getOrphanComments());
        if (orphans.isEmpty())
            return;
        Position lastChildEnd = null;
        for (Node child : node.getChildNodes())
        {
            if (child instanceof Comment || child.getRange().isEmpty())
                continue;
            Position end = child.getRange().get().end;
            if (lastChildEnd == null || end.isAfter(lastChildEnd))
                lastChildEnd = end;
        }
        orphans.sort(Comparator.comparing(c -> c.getRange().map(r -> r.begin).orElse(Position.HOME)));
        for (Comment c : orphans)
        {
            if (c.getRange().isEmpty())
                continue;
            if (lastChildEnd == null || c.getRange().get().begin.isAfter(lastChildEnd))
                c.accept(this, null);
        }
    }
}